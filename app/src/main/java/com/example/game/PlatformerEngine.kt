package com.example.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Fixed-timestep 60fps 2D precision platformer engine.
 * World coordinates are in logical tile units (1 tile = 1.0f).
 */
data class PlatRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
) {
    val left: Float get() = x
    val right: Float get() = x + w
    val top: Float get() = y
    val bottom: Float get() = y + h

    fun overlaps(other: PlatRect): Boolean =
        left < other.right && right > other.left && top < other.bottom && bottom > other.top
}

enum class PlatformStyle {
    GRASS,
    STONE,
    MOVING,
    BOUNCE
}

data class PlatTile(
    val id: Int,
    val baseX: Float,
    val baseY: Float,
    val w: Float,
    val h: Float,
    val style: PlatformStyle = PlatformStyle.GRASS,
    val moveRangeX: Float = 0f,
    val moveSpeed: Float = 0f,
    val phase: Float = 0f,
    val bounceAnim: Float = 0f
) {
    fun currentX(time: Float): Float =
        if (style == PlatformStyle.MOVING && moveRangeX > 0f) {
            baseX + kotlin.math.sin(time * moveSpeed + phase) * moveRangeX
        } else baseX

    fun rectAt(time: Float): PlatRect = PlatRect(currentX(time), baseY, w, h)
}

data class PlatSpike(
    val x: Float,
    val y: Float,
    val count: Int = 1, // horizontal spike strip width in tiles
    val pointUp: Boolean = true
) {
    /** Full visual bounds (in tile units). */
    val visualRect: PlatRect get() = PlatRect(x, y, count.toFloat(), 0.72f)

    /** Slightly inset, fair collision hitbox clearly outlined in bright red. */
    val hitbox: PlatRect
        get() = if (pointUp) {
            PlatRect(x + 0.16f, y + 0.24f, count - 0.32f, 0.48f)
        } else {
            PlatRect(x + 0.16f, y, count - 0.32f, 0.48f)
        }
}

data class PlatCoin(
    val id: Int,
    val x: Float,
    val y: Float,
    val collected: Boolean = false
)

data class PlatParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val colorArgb: Long,
    val life: Float,
    val maxLife: Float
)

data class PlatCheckpoint(
    val x: Float,
    val y: Float,
    val activated: Boolean = false
)

enum class PlatPhase {
    START,
    PLAYING,
    PAUSED,
    GAME_OVER,
    STAGE_CLEAR
}

data class PlatInput(
    val left: Boolean = false,
    val right: Boolean = false,
    val jumpHeld: Boolean = false,
    val jumpJustPressed: Boolean = false
)

data class PlatPlayer(
    val x: Float = 2f,
    val y: Float = 6f,
    val w: Float = 0.76f,
    val h: Float = 0.86f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facingRight: Boolean = true,
    val grounded: Boolean = false,
    val coyoteTimer: Float = 0f,
    val jumpBufferTimer: Float = 0f,
    val jumpsLeft: Int = 2,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val animTime: Float = 0f,
    val scarfTrail: List<Pair<Float, Float>> = emptyList(),
    val alive: Boolean = true
) {
    val hitbox: PlatRect get() = PlatRect(x + 0.06f, y + 0.04f, w - 0.12f, h - 0.04f)
}

data class PlatformerState(
    val stageIndex: Int = 1,
    val phase: PlatPhase = PlatPhase.START,
    val player: PlatPlayer = PlatPlayer(),
    val platforms: List<PlatTile> = emptyList(),
    val spikes: List<PlatSpike> = emptyList(),
    val coins: List<PlatCoin> = emptyList(),
    val checkpoints: List<PlatCheckpoint> = emptyList(),
    val goalX: Float = 48f,
    val goalY: Float = 6f,
    val spawnX: Float = 2f,
    val spawnY: Float = 6f,
    val worldTime: Float = 0f,
    val score: Int = 0,
    val bestScore: Int = 0,
    val coinsCollected: Int = 0,
    val hearts: Int = 3,
    val invulnTimer: Float = 0f,
    val camX: Float = 4f,
    val camY: Float = 5.5f,
    val camShake: Float = 0f,
    val particles: List<PlatParticle> = emptyList(),
    val showHitboxes: Boolean = true
)

object PlatformerEngine {

    private const val GRAVITY = 30.5f
    private const val MAX_FALL = 18.5f
    private const val MOVE_SPEED = 7.4f
    private const val GROUND_ACCEL = 58f
    private const val AIR_ACCEL = 38f
    private const val GROUND_FRICTION = 52f
    private const val AIR_FRICTION = 16f
    private const val JUMP_VEL = -12.6f
    private const val DOUBLE_JUMP_VEL = -11.4f
    private const val BOUNCE_VEL = -17.2f
    private const val COYOTE_TIME = 0.11f
    private const val JUMP_BUFFER = 0.13f

    fun createStage(stageIndex: Int, bestScore: Int = 0, showHitboxes: Boolean = true): PlatformerState {
        val safeStage = stageIndex.coerceIn(1, 3)
        val platforms = mutableListOf<PlatTile>()
        val spikes = mutableListOf<PlatSpike>()
        val coins = mutableListOf<PlatCoin>()
        val checkpoints = mutableListOf<PlatCheckpoint>()
        var pid = 1
        var cid = 1

        fun addPlat(x: Float, y: Float, w: Float, h: Float = 1.6f, style: PlatformStyle = PlatformStyle.GRASS, range: Float = 0f, speed: Float = 1.4f) {
            platforms.add(PlatTile(pid++, x, y, w, h, style, range, speed, pid * 0.7f))
        }
        fun addCoinsArc(startX: Float, endX: Float, peakY: Float, baseY: Float, count: Int) {
            for (i in 0 until count) {
                val t = if (count == 1) 0.5f else i.toFloat() / (count - 1)
                val cx = startX + (endX - startX) * t
                val arch = 4f * t * (1f - t)
                val cy = baseY + (peakY - baseY) * arch
                coins.add(PlatCoin(cid++, cx, cy))
            }
        }

        val goalX: Float
        val goalY: Float

        when (safeStage) {
            1 -> { // Meadow Run — crisp intro to jumps, clear red spikes, spring pad
                addPlat(0f, 8f, 11f, 3.5f, PlatformStyle.GRASS)
                addCoinsArc(4f, 7f, 5.8f, 6.9f, 3)
                spikes.add(PlatSpike(7.5f, 7.28f, count = 2))

                addPlat(12.5f, 7.5f, 8f, 4f, PlatformStyle.GRASS)
                addCoinsArc(14f, 18.5f, 5.2f, 6.4f, 4)
                spikes.add(PlatSpike(16f, 6.78f, count = 1))

                // Bounce pad crossing wide spike gap
                addPlat(21.5f, 8f, 4f, 3.5f, PlatformStyle.STONE)
                addPlat(23.5f, 7.5f, 1.4f, 0.5f, PlatformStyle.BOUNCE)
                addPlat(26f, 9f, 5f, 2f, PlatformStyle.STONE)
                spikes.add(PlatSpike(26.2f, 8.28f, count = 4))
                addCoinsArc(25f, 30f, 2.8f, 5.2f, 5)

                checkpoints.add(PlatCheckpoint(32.5f, 4.7f))
                addPlat(31f, 5.5f, 9f, 6f, PlatformStyle.GRASS)
                spikes.add(PlatSpike(35.5f, 4.78f, count = 2))

                // Moving bridge
                addPlat(42.5f, 6.2f, 3.5f, 0.9f, PlatformStyle.MOVING, range = 1.8f, speed = 1.8f)
                addCoinsArc(42f, 47f, 4.0f, 4.9f, 3)

                addPlat(49f, 6f, 9f, 5.5f, PlatformStyle.GRASS)
                goalX = 55f
                goalY = 4.6f
            }
            2 -> { // Red Spike Canyon — faster rhythm, double-jumps, moving stones
                addPlat(0f, 8f, 8f, 3.5f, PlatformStyle.GRASS)
                addPlat(9.5f, 7.2f, 6f, 4.3f, PlatformStyle.STONE)
                spikes.add(PlatSpike(11.5f, 6.48f, count = 2))
                addCoinsArc(10.5f, 14.5f, 4.4f, 6.0f, 4)

                addPlat(17f, 6.5f, 4f, 1.0f, PlatformStyle.MOVING, range = 1.5f, speed = 2.1f)
                addPlat(23f, 8f, 10f, 3.5f, PlatformStyle.GRASS)
                spikes.add(PlatSpike(25f, 7.28f, count = 2))
                spikes.add(PlatSpike(29f, 7.28f, count = 2))
                addCoinsArc(24.5f, 31.5f, 4.8f, 6.2f, 5)

                checkpoints.add(PlatCheckpoint(34.5f, 6.2f))
                addPlat(33.5f, 7f, 4.5f, 4.5f, PlatformStyle.STONE)
                addPlat(35.5f, 6.5f, 1.4f, 0.5f, PlatformStyle.BOUNCE)

                addPlat(39.5f, 4.2f, 6.5f, 0.9f, PlatformStyle.STONE)
                spikes.add(PlatSpike(42f, 3.48f, count = 1))
                addCoinsArc(40f, 45f, 1.8f, 2.9f, 4)

                addPlat(48f, 6.5f, 3.5f, 0.9f, PlatformStyle.MOVING, range = 2.0f, speed = 2.3f)
                addPlat(54f, 6f, 9f, 5.5f, PlatformStyle.GRASS)
                spikes.add(PlatSpike(56f, 5.28f, count = 2))
                goalX = 60.5f
                goalY = 4.6f
            }
            else -> { // Sky Citadel — high-contrast precision gauntlet
                addPlat(0f, 8f, 7f, 3.5f, PlatformStyle.GRASS)
                addPlat(8.5f, 7.2f, 3.8f, 0.9f, PlatformStyle.STONE)
                spikes.add(PlatSpike(9.5f, 6.48f, count = 1))
                addCoinsArc(8.5f, 13f, 4.5f, 6.0f, 4)

                addPlat(14f, 6.2f, 3.4f, 0.9f, PlatformStyle.MOVING, range = 1.6f, speed = 2.4f)
                addPlat(19.5f, 5.2f, 7f, 0.9f, PlatformStyle.STONE)
                spikes.add(PlatSpike(21.2f, 4.48f, count = 1))
                spikes.add(PlatSpike(24.0f, 4.48f, count = 1))
                addCoinsArc(20f, 25.5f, 2.6f, 4.0f, 5)

                addPlat(28.5f, 7.5f, 4f, 4f, PlatformStyle.GRASS)
                addPlat(30.3f, 7.0f, 1.4f, 0.5f, PlatformStyle.BOUNCE)
                checkpoints.add(PlatCheckpoint(29.2f, 6.7f))

                addPlat(34.5f, 4.2f, 4f, 0.9f, PlatformStyle.MOVING, range = 2.2f, speed = 2.6f)
                addPlat(41.5f, 6.8f, 8f, 4.7f, PlatformStyle.STONE)
                spikes.add(PlatSpike(43.2f, 6.08f, count = 2))
                spikes.add(PlatSpike(47.0f, 6.08f, count = 1))
                addCoinsArc(42f, 49f, 3.5f, 5.2f, 5)

                addPlat(51.5f, 5.6f, 3.6f, 0.9f, PlatformStyle.MOVING, range = 1.5f, speed = 2.8f)
                addPlat(57.5f, 5.2f, 9.5f, 6.3f, PlatformStyle.GRASS)
                spikes.add(PlatSpike(59.8f, 4.48f, count = 2))
                goalX = 64.2f
                goalY = 3.8f
            }
        }

        return PlatformerState(
            stageIndex = safeStage,
            phase = PlatPhase.START,
            player = PlatPlayer(x = 2.0f, y = 6.9f, scarfTrail = List(6) { 2.0f to 7.2f }),
            platforms = platforms,
            spikes = spikes,
            coins = coins,
            checkpoints = checkpoints,
            goalX = goalX,
            goalY = goalY,
            spawnX = 2.0f,
            spawnY = 6.9f,
            bestScore = bestScore,
            camX = 5.5f,
            camY = 5.8f,
            showHitboxes = showHitboxes
        )
    }

    fun step(state: PlatformerState, input: PlatInput, dt: Float): StepResult {
        val t = state.worldTime + dt
        val updatedParticles = stepParticles(state.particles, dt)
        val newShake = if (state.camShake > 0.02f) state.camShake * 0.84f else 0f

        if (state.phase != PlatPhase.PLAYING) {
            return StepResult(
                state.copy(
                    worldTime = t,
                    particles = updatedParticles,
                    camShake = newShake
                ),
                events = emptyList()
            )
        }

        val events = mutableListOf<PlatEvent>()
        var p = state.player
        var coins = state.coins
        var checkpoints = state.checkpoints
        var platforms = state.platforms.map {
            if (it.bounceAnim > 0f) it.copy(bounceAnim = max(0f, it.bounceAnim - dt * 5f)) else it
        }
        var score = state.score
        var coinsCollected = state.coinsCollected
        var hearts = state.hearts
        var invuln = max(0f, state.invulnTimer - dt)
        var spawnX = state.spawnX
        var spawnY = state.spawnY
        var particles = updatedParticles
        var camShake = newShake

        // Horizontal movement with smooth accel & friction
        val dir = (if (input.right) 1f else 0f) - (if (input.left) 1f else 0f)
        val accel = if (p.grounded) GROUND_ACCEL else AIR_ACCEL
        val friction = if (p.grounded) GROUND_FRICTION else AIR_FRICTION
        var vx = p.vx
        if (dir != 0f) {
            vx = (vx + dir * accel * dt).coerceIn(-MOVE_SPEED, MOVE_SPEED)
        } else {
            val decel = friction * dt
            vx = if (abs(vx) <= decel) 0f else vx - kotlin.math.sign(vx) * decel
        }
        val facingRight = if (dir != 0f) dir > 0f else p.facingRight

        // Coyote & jump buffer timers
        val coyote = if (p.grounded) COYOTE_TIME else max(0f, p.coyoteTimer - dt)
        val jumpBuf = if (input.jumpJustPressed) JUMP_BUFFER else max(0f, p.jumpBufferTimer - dt)

        // Gravity & variable jump height cut
        var vy = p.vy + GRAVITY * dt
        if (!input.jumpHeld && vy < -4.2f) {
            vy += GRAVITY * 1.15f * dt
        }
        vy = min(vy, MAX_FALL)

        var jumpsLeft = p.jumpsLeft
        var scaleX = p.scaleX
        var scaleY = p.scaleY
        var finalJumpBuf = jumpBuf

        if (jumpBuf > 0f && coyote > 0f) {
            vy = JUMP_VEL
            jumpsLeft = 1
            finalJumpBuf = 0f
            scaleX = 0.78f
            scaleY = 1.24f
            events.add(PlatEvent.JUMP)
            particles = spawnBurst(particles, p.x + p.w / 2f, p.y + p.h, 6, 0xFF94F7FF, 2.5f)
        } else if (input.jumpJustPressed && !p.grounded && jumpsLeft > 0) {
            vy = DOUBLE_JUMP_VEL
            jumpsLeft = 0
            finalJumpBuf = 0f
            scaleX = 0.74f
            scaleY = 1.28f
            events.add(PlatEvent.DOUBLE_JUMP)
            particles = spawnBurst(particles, p.x + p.w / 2f, p.y + p.h, 8, 0xFF00F0FF, 3.6f)
        }

        // Move X and resolve solid platform collisions
        var nx = (p.x + vx * dt).coerceAtLeast(0.1f)
        var ny = p.y
        for (plat in platforms) {
            val rect = plat.rectAt(t)
            val pr = PlatRect(nx, ny, p.w, p.h)
            if (pr.overlaps(rect)) {
                if (vx > 0f) nx = rect.left - p.w
                else if (vx < 0f) nx = rect.right
                vx = 0f
            }
        }

        // Move Y and resolve collisions + carry moving platform delta
        val wasGrounded = p.grounded
        var grounded = false
        ny += vy * dt
        for (i in platforms.indices) {
            val plat = platforms[i]
            val rect = plat.rectAt(t)
            val pr = PlatRect(nx, ny, p.w, p.h)
            if (pr.overlaps(rect)) {
                if (vy >= 0f && p.y + p.h <= rect.top + 0.45f) {
                    ny = rect.top - p.h
                    if (plat.style == PlatformStyle.BOUNCE) {
                        vy = BOUNCE_VEL
                        grounded = false
                        jumpsLeft = 1
                        scaleX = 0.72f
                        scaleY = 1.34f
                        platforms = platforms.toMutableList().also { it[i] = plat.copy(bounceAnim = 1f) }
                        events.add(PlatEvent.BOUNCE)
                        particles = spawnBurst(particles, nx + p.w / 2f, ny + p.h, 10, 0xFFFFC93C, 4.2f)
                    } else {
                        if (!wasGrounded && vy > 4.5f) {
                            scaleX = 1.24f
                            scaleY = 0.78f
                            particles = spawnBurst(particles, nx + p.w / 2f, ny + p.h, 5, 0xFFD9E6FF, 2.2f)
                        }
                        vy = 0f
                        grounded = true
                        jumpsLeft = 2
                        // Carry player horizontally with moving platform
                        if (plat.style == PlatformStyle.MOVING) {
                            val dx = plat.currentX(t) - plat.currentX(state.worldTime)
                            nx += dx
                        }
                    }
                } else if (vy < 0f) {
                    ny = rect.bottom
                    vy = 0f
                }
            }
        }

        // Running dust puff
        if (grounded && abs(vx) > 4.2f && Random.nextFloat() < 0.22f) {
            particles = (particles + PlatParticle(
                x = nx + p.w / 2f - (if (facingRight) 0.25f else -0.25f),
                y = ny + p.h - 0.05f,
                vx = -vx * 0.16f + (Random.nextFloat() - 0.5f) * 0.8f,
                vy = -0.8f - Random.nextFloat() * 0.8f,
                size = 0.10f + Random.nextFloat() * 0.08f,
                colorArgb = 0xCCFFFFFF,
                life = 0.28f,
                maxLife = 0.28f
            )).takeLast(90)
        }

        // Smooth squash/stretch recovery
        scaleX += (1f - scaleX) * min(1f, dt * 14f)
        scaleY += (1f - scaleY) * min(1f, dt * 14f)

        // Scarf trail update
        val headX = nx + p.w / 2f - (if (facingRight) 0.2f else -0.2f)
        val headY = ny + p.h * 0.42f
        val oldTrail = p.scarfTrail.ifEmpty { List(6) { headX to headY } }
        val newTrail = mutableListOf(headX to headY)
        for (i in 1 until oldTrail.size) {
            val prev = newTrail[i - 1]
            val cur = oldTrail[i]
            val tx = cur.first + (prev.first - (if (facingRight) 0.16f else -0.16f) - cur.first) * min(1f, dt * 22f)
            val ty = cur.second + (prev.second + 0.03f - cur.second) * min(1f, dt * 18f)
            newTrail.add(tx to ty)
        }

        p = p.copy(
            x = nx,
            y = ny,
            vx = vx,
            vy = vy,
            facingRight = facingRight,
            grounded = grounded,
            coyoteTimer = if (grounded) COYOTE_TIME else coyote,
            jumpBufferTimer = finalJumpBuf,
            jumpsLeft = jumpsLeft,
            scaleX = scaleX,
            scaleY = scaleY,
            animTime = p.animTime + dt * (if (abs(vx) > 0.5f) 11f else 4f),
            scarfTrail = newTrail
        )

        // Collect coins
        val pHit = p.hitbox
        val updatedCoins = coins.map { coin ->
            if (!coin.collected && pHit.overlaps(PlatRect(coin.x - 0.35f, coin.y - 0.35f, 0.7f, 0.7f))) {
                score += 100
                coinsCollected++
                events.add(PlatEvent.COIN)
                particles = spawnBurst(particles, coin.x, coin.y, 8, 0xFFFFD166, 3.8f)
                coin.copy(collected = true)
            } else coin
        }

        // Checkpoints
        checkpoints = checkpoints.map { cp ->
            if (!cp.activated && abs(p.x - cp.x) < 0.85f && abs(p.y - cp.y) < 1.8f) {
                spawnX = cp.x
                spawnY = cp.y - 0.2f
                score += 150
                events.add(PlatEvent.CHECKPOINT)
                particles = spawnBurst(particles, cp.x, cp.y, 12, 0xFF2EE59D, 4.4f)
                cp.copy(activated = true)
            } else cp
        }

        // Red Spike Hitbox collision check or Pit Fall
        val hitSpike = invuln <= 0f && state.spikes.any { pHit.overlaps(it.hitbox) }
        val fellOut = p.y > 14.5f
        var phase = state.phase

        if (hitSpike || fellOut) {
            hearts -= 1
            camShake = 0.55f
            particles = spawnBurst(particles, p.x + p.w / 2f, p.y + p.h / 2f, 22, 0xFFFF2442, 6.2f)
            events.add(PlatEvent.HURT)
            if (hearts <= 0) {
                phase = PlatPhase.GAME_OVER
                p = p.copy(alive = false)
            } else {
                // Instant crisp respawn at last checkpoint
                p = p.copy(
                    x = spawnX,
                    y = spawnY,
                    vx = 0f,
                    vy = -2f,
                    grounded = false,
                    jumpsLeft = 2
                )
                invuln = 1.25f
            }
        }

        // Goal Portal Check
        val goalRect = PlatRect(state.goalX - 0.65f, state.goalY - 0.9f, 1.3f, 2.0f)
        if (phase == PlatPhase.PLAYING && pHit.overlaps(goalRect)) {
            score += 500 + hearts * 150
            phase = PlatPhase.STAGE_CLEAR
            particles = spawnBurst(particles, state.goalX, state.goalY, 26, 0xFF00F0FF, 6.5f)
            events.add(PlatEvent.STAGE_CLEAR)
        }

        // Smooth Look-Ahead Camera Framing
        val lookAheadX = if (p.facingRight) 2.9f else -1.5f
        val targetCamX = (p.x + p.w / 2f + lookAheadX).coerceAtLeast(5.0f)
        val targetCamY = (p.y + 0.4f).coerceIn(3.8f, 7.2f)
        val camX = state.camX + (targetCamX - state.camX) * min(1f, dt * 6.5f)
        val camY = state.camY + (targetCamY - state.camY) * min(1f, dt * 4.5f)

        val progressScore = max(score, (p.x * 18f).toInt() + coinsCollected * 100)
        return StepResult(
            state = state.copy(
                phase = phase,
                player = p,
                platforms = platforms,
                coins = updatedCoins,
                checkpoints = checkpoints,
                spawnX = spawnX,
                spawnY = spawnY,
                worldTime = t,
                score = progressScore,
                bestScore = max(state.bestScore, progressScore),
                coinsCollected = coinsCollected,
                hearts = hearts,
                invulnTimer = invuln,
                camX = camX,
                camY = camY,
                camShake = camShake,
                particles = particles
            ),
            events = events
        )
    }

    private fun stepParticles(list: List<PlatParticle>, dt: Float): List<PlatParticle> =
        list.mapNotNull { pt ->
            val life = pt.life - dt
            if (life <= 0f) null
            else pt.copy(
                x = pt.x + pt.vx * dt,
                y = pt.y + pt.vy * dt,
                vy = pt.vy + 12f * dt,
                life = life
            )
        }

    private fun spawnBurst(
        base: List<PlatParticle>,
        cx: Float,
        cy: Float,
        count: Int,
        colorArgb: Long,
        speed: Float
    ): List<PlatParticle> {
        val add = List(count) {
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val spd = speed * (0.4f + Random.nextFloat() * 0.7f)
            PlatParticle(
                x = cx,
                y = cy,
                vx = kotlin.math.cos(angle) * spd,
                vy = kotlin.math.sin(angle) * spd - 1.5f,
                size = 0.12f + Random.nextFloat() * 0.10f,
                colorArgb = colorArgb,
                life = 0.35f + Random.nextFloat() * 0.25f,
                maxLife = 0.6f
            )
        }
        return (base + add).takeLast(90)
    }
}

enum class PlatEvent {
    JUMP,
    DOUBLE_JUMP,
    BOUNCE,
    COIN,
    CHECKPOINT,
    HURT,
    STAGE_CLEAR
}

data class StepResult(
    val state: PlatformerState,
    val events: List<PlatEvent>
)
