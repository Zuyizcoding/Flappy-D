"""
neat_train.py  –  Train a NEAT agent to play Flappy D.

Usage:
    cd neat_python
    pip install -r requirements.txt
    python neat_train.py

On completion the winner genome is exported to:
    ../app/src/main/assets/neat_winner.json
which Android loads via AIController.java.
"""

import json
import math
import os
import sys

import neat

from flappy_sim import FlappySim

# ── Paths ─────────────────────────────────────────────────────────────────────
SCRIPT_DIR   = os.path.dirname(os.path.abspath(__file__))
CONFIG_PATH  = os.path.join(SCRIPT_DIR, "neat_config.txt")
ASSET_DIR    = os.path.join(SCRIPT_DIR, "..", "app", "src", "main", "assets")
OUTPUT_JSON  = os.path.join(ASSET_DIR, "neat_winner.json")
MAX_GENS     = 50
RUNS_PER_GEN = 3   # average fitness over N independent runs per genome


# ── Fitness function ──────────────────────────────────────────────────────────
def eval_genome(genome, config):
    """Evaluate a single genome; called by neat.ParallelEvaluator or directly."""
    net = neat.nn.FeedForwardNetwork.create(genome, config)
    total_score = 0

    for _ in range(RUNS_PER_GEN):
        sim = FlappySim()
        while sim.alive:
            inputs = sim.get_inputs()
            output = net.activate(inputs)
            jump   = output[0] > 0.5
            sim.step(jump)
        total_score += sim.score

    # Fitness = average score + small survival bonus
    return total_score / RUNS_PER_GEN + 1


def eval_genomes(genomes, config):
    for genome_id, genome in genomes:
        genome.fitness = eval_genome(genome, config)


# ── Genome → JSON export ──────────────────────────────────────────────────────
def export_winner(winner, config):
    """Serialise the winner genome to a JSON format readable by AIController.java."""
    os.makedirs(ASSET_DIR, exist_ok=True)

    nodes_data = []
    for nid, node in winner.nodes.items():
        nodes_data.append({
            "id":   nid,
            "bias": node.bias,
        })

    conns_data = []
    for key, conn in winner.connections.items():
        conns_data.append({
            "in":      key[0],
            "out":     key[1],
            "weight":  conn.weight,
            "enabled": conn.enabled,
        })

    genome_json = {
        "nodes":       nodes_data,
        "connections": conns_data,
    }

    with open(OUTPUT_JSON, "w") as f:
        json.dump(genome_json, f, indent=2)

    print(f"\n✅  Winner genome saved to:\n    {OUTPUT_JSON}")


# ── Main ──────────────────────────────────────────────────────────────────────
def run():
    config = neat.Config(
        neat.DefaultGenome,
        neat.DefaultReproduction,
        neat.DefaultSpeciesSet,
        neat.DefaultStagnation,
        CONFIG_PATH,
    )

    population = neat.Population(config)

    # Reporters
    population.add_reporter(neat.StdOutReporter(True))
    stats = neat.StatisticsReporter()
    population.add_reporter(stats)

    # Run evolution
    winner = population.run(eval_genomes, MAX_GENS)

    print(f"\nBest genome fitness: {winner.fitness:.2f}")
    export_winner(winner, config)


if __name__ == "__main__":
    run()
