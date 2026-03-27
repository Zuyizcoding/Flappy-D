package com.flappyd

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.nio.charset.StandardCharsets

/**
 * Loads a trained NEAT genome from assets/neat_winner.json and runs
 * a feedforward pass each frame to decide whether to jump.
 *
 * Inputs (4):  birdY_norm, velY_norm, distToNextPipe_norm, gapCenterY_norm
 * Output (1):  node 4 — value > 0.5 → jump
 */
class AIController(context: Context) {

    companion object {
        private const val TAG      = "AIController"
        private const val OUT_NODE = 0   // neat-python default output node ID is 0
        private const val N_IN     = 4
    }

    private val bias    = mutableMapOf<Int, Double>()
    private val inEdges = mutableMapOf<Int, MutableList<Int>>()  // dst → [src]
    private val weights = mutableMapOf<String, Double>()         // "src_dst" → weight
    private var loaded  = false

    init {
        try {
            val json = context.assets.open(Constants.NEAT_WINNER_ASSET).use {
                String(it.readBytes(), StandardCharsets.UTF_8)
            }
            parseGenome(JSONObject(json))
            loaded = true
            Log.d(TAG, "NEAT genome loaded OK.")
        } catch (e: Exception) {
            Log.w(TAG, "Genome not found — using fallback heuristic.", e)
        }
    }

    private fun parseGenome(root: JSONObject) {
        val nodes = root.getJSONArray("nodes")
        repeat(nodes.length()) {
            val n = nodes.getJSONObject(it)
            bias[n.getInt("id")] = n.optDouble("bias", 0.0)
        }
        val conns = root.getJSONArray("connections")
        repeat(conns.length()) {
            val c = conns.getJSONObject(it)
            if (!c.optBoolean("enabled", true)) return@repeat
            val src = c.getInt("in"); val dst = c.getInt("out")
            weights["${src}_${dst}"] = c.getDouble("weight")
            inEdges.getOrPut(dst) { mutableListOf() }.add(src)
        }
    }

    fun shouldJump(bird: Bird, nextPipe: Pipe?, screenW: Int, screenH: Int): Boolean {
        if (nextPipe == null) return false
        val birdYN = bird.y / screenH

        // Scale velocity back to the 2400px reference frame used in Python training
        val scaleY = screenH / 2400f
        val standardizedVel = bird.velocityY / scaleY
        val velYN  = (standardizedVel + 20f) / 40f
        
        val distN  = ((nextPipe.x - bird.x) / screenW).coerceIn(0f, 1f)
        val gapN   = ((nextPipe.gapTop + nextPipe.gapBottom) / 2f) / screenH

        if (!loaded) return birdYN > gapN + 0.05f   // heuristic fallback

        val inputs = doubleArrayOf(birdYN.toDouble(), velYN.toDouble(),
                                   distN.toDouble(),  gapN.toDouble())
        return forwardPass(inputs) > 0.5
    }

    private fun forwardPass(inputs: DoubleArray): Double {
        val act = mutableMapOf<Int, Double>()
        // neat-python uses -1, -2, -3, etc. for input nodes
        repeat(N_IN) { act[-(it + 1)] = inputs[it] }
        
        // Ensure inputs are kept standard and we compute hidden/output nodes properly.
        // We must sort nodes topologically, or evaluate iteratively. Since it's feedforward,
        // we can just evaluate any node whose dependencies are already evaluated.
        var pending = bias.keys.toMutableSet()
        while (pending.isNotEmpty()) {
            val evaluable = pending.filter { nodeId ->
                val edges = inEdges[nodeId] ?: emptyList()
                edges.all { act.containsKey(it) }
            }
            if (evaluable.isEmpty()) {
                // If there are loops or missing nodes, just force evaluate remaining
                for (nodeId in pending) {
                    var sum = bias[nodeId] ?: 0.0
                    inEdges[nodeId]?.forEach { src ->
                        sum += (weights["${src}_${nodeId}"] ?: 0.0) * (act[src] ?: 0.0)
                    }
                    act[nodeId] = sigmoid(sum)
                }
                break
            }
            for (nodeId in evaluable) {
                var sum = bias[nodeId] ?: 0.0
                inEdges[nodeId]?.forEach { src ->
                    sum += (weights["${src}_${nodeId}"] ?: 0.0) * (act[src] ?: 0.0)
                }
                act[nodeId] = sigmoid(sum)
                pending.remove(nodeId)
            }
        }
        return act[OUT_NODE] ?: 0.0
    }

    private fun sigmoid(x: Double) = 1.0 / (1.0 + Math.exp(-x))
}
