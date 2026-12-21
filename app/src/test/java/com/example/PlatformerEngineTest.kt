package com.example

import com.example.game.PlatInput
import com.example.game.PlatPhase
import com.example.game.PlatformerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformerEngineTest {

    @Test
    fun stageLoadsWithSpikesAndValidStartPhase() {
        val s1 = PlatformerEngine.createStage(1)
        assertEquals(PlatPhase.START, s1.phase)
        assertTrue(s1.spikes.isNotEmpty())
        assertTrue(s1.platforms.isNotEmpty())
        assertTrue(s1.coins.isNotEmpty())
    }

    @Test
    fun movementAndJumpProduceSmoothVelocity() {
        var s = PlatformerEngine.createStage(1).copy(phase = PlatPhase.PLAYING)
        // Settle onto ground
        repeat(30) {
            s = PlatformerEngine.step(s, PlatInput(), 1f / 60f).state
        }
        assertTrue(s.player.grounded)
        val startX = s.player.x
        val startY = s.player.y

        s = PlatformerEngine.step(s, PlatInput(right = true, jumpHeld = true, jumpJustPressed = true), 1f / 60f).state
        repeat(10) {
            s = PlatformerEngine.step(s, PlatInput(right = true, jumpHeld = true), 1f / 60f).state
        }
        assertTrue(s.player.x > startX + 0.5f)
        assertTrue(s.player.y < startY - 0.5f)
    }

    @Test
    fun redSpikeHitboxTriggersDamage() {
        var s = PlatformerEngine.createStage(1).copy(phase = PlatPhase.PLAYING, hearts = 1)
        val spike = s.spikes.first()
        s = s.copy(player = s.player.copy(x = spike.hitbox.x, y = spike.hitbox.y - 0.2f))
        val res = PlatformerEngine.step(s, PlatInput(), 1f / 60f)
        assertEquals(PlatPhase.GAME_OVER, res.state.phase)
    }
}
