"""
flappy_sim.py  –  Headless Flappy D simulation mirroring Android physics.
Used by neat_train.py to evaluate genomes without a display.
"""
import random


class FlappySim:
    """Pure-Python, headless simulation of Flappy D physics."""

    # Base 1080x2400 virtual resolution constants matching Android floaty physics
    SCREEN_W      = 1080
    SCREEN_H      = 2400
    GRAVITY       = 0.6
    JUMP_FORCE    = -14.0
    PIPE_SPEED    = 6.0
    PIPE_SPEED_INC = 0.3        # per 5 score
    PIPE_WIDTH    = 194
    HITBOX_SHRINK = 0.75
    BIRD_SIZE     = 108
    SPAWN_DIST    = 720
    MAX_FRAMES    = 18000       # 5-minute safety cap

    def __init__(self):
        self.reset()

    def reset(self):
        self.bird_x  = self.SCREEN_W // 4
        self.bird_y  = float(self.SCREEN_H // 2)
        self.vel_y   = 0.0
        self.score   = 0
        self.alive   = True
        self.frame   = 0
        self.pipes   = []          # [{'x', 'gap_top', 'gap_bottom', 'scored'}]
        self.last_center = None
        self._spawn_pipe()

    # ── Bird helpers ──────────────────────────────────────────────────────────
    def _hitbox(self):
        shrink = self.BIRD_SIZE * (1 - self.HITBOX_SHRINK) / 2
        hs     = self.BIRD_SIZE / 2
        return (self.bird_x - hs + shrink, self.bird_y - hs + shrink,
                self.bird_x + hs - shrink, self.bird_y + hs - shrink)

    # ── Pipe helpers ──────────────────────────────────────────────────────────
    def _spawn_pipe(self):
        gap_size = 400
        margin = gap_size // 2 + 240
        
        if self.last_center is None:
            center = random.randint(margin, self.SCREEN_H - margin)
        else:
            max_delta = 840
            min_center = max(float(margin), self.last_center - max_delta)
            max_center = min(float(self.SCREEN_H - margin), self.last_center + max_delta)
            center = random.uniform(min_center, max_center)
            
        self.last_center = center
        
        self.pipes.append({
            'x':         float(self.SCREEN_W),
            'gap_top':   center - gap_size / 2.0,
            'gap_bottom':center + gap_size / 2.0,
            'scored':    False,
        })

    def _pipe_speed(self):
        return self.PIPE_SPEED + (self.score // 5) * self.PIPE_SPEED_INC

    # ── Step ─────────────────────────────────────────────────────────────────
    def step(self, jump: bool):
        """Advance one frame.  Returns (inputs, reward, done)."""
        if not self.alive:
            return self.get_inputs(), 0, True

        # Jump
        if jump:
            self.vel_y = self.JUMP_FORCE

        # Physics
        self.vel_y  = min(self.vel_y + self.GRAVITY, 20.0)
        self.bird_y += self.vel_y
        self.frame  += 1

        speed = self._pipe_speed()

        # Move & score pipes
        new_score = 0
        for p in self.pipes:
            p['x'] -= speed
            if not p['scored'] and self.bird_x > p['x'] + self.PIPE_WIDTH / 2:
                p['scored'] = True
                new_score  += 1
        self.score += new_score

        # Remove off-screen pipes
        self.pipes = [p for p in self.pipes if p['x'] + self.PIPE_WIDTH > 0]

        # Spawn pipeline (distance-based)
        if not self.pipes or (self.SCREEN_W - self.pipes[-1]['x']) >= self.SPAWN_DIST:
            self._spawn_pipe()

        # Collision
        hx1, hy1, hx2, hy2 = self._hitbox()
        if hy1 <= 0 or hy2 >= self.SCREEN_H:
            self.alive = False
            return self.get_inputs(), 0, True

        for p in self.pipes:
            px1, px2 = p['x'], p['x'] + self.PIPE_WIDTH
            # Only check pipes near the bird
            if hx2 < px1 or hx1 > px2:
                continue
            if hy1 < p['gap_top'] or hy2 > p['gap_bottom']:
                self.alive = False
                return self.get_inputs(), 0, True

        # Frame cap
        if self.frame >= self.MAX_FRAMES:
            self.alive = False

        return self.get_inputs(), new_score, not self.alive

    # ── Observation ──────────────────────────────────────────────────────────
    def get_inputs(self):
        """4-element list that matches AIController.java's expectations."""
        bird_y_n = self.bird_y / self.SCREEN_H
        vel_y_n  = (self.vel_y + 20.0) / 40.0

        # Nearest pipe ahead of bird
        ahead = [p for p in self.pipes if p['x'] + self.PIPE_WIDTH > self.bird_x]
        if ahead:
            nxt        = min(ahead, key=lambda p: p['x'])
            dist_n     = min(1.0, max(0.0, (nxt['x'] - self.bird_x) / self.SCREEN_W))
            gap_center = (nxt['gap_top'] + nxt['gap_bottom']) / 2.0
            gap_n      = gap_center / self.SCREEN_H
        else:
            dist_n = 1.0
            gap_n  = 0.5

        return [bird_y_n, vel_y_n, dist_n, gap_n]
