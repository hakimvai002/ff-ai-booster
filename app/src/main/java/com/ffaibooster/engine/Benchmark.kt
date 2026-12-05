package com.ffaibooster.engine

import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Short, real CPU micro-benchmark (~1.2 s). Runs a mixed integer/float workload on every
 * core and on a single core, and reports a score = work units per second / 1000.
 * The result is MEASURED on this phone right now, so it also reflects throttling.
 */
object Benchmark {

    data class Result(val singleCore: Int, val multiCore: Int) {
        /** Combined score used by PerformanceAnalyzer. */
        val score: Int get() = (singleCore * 0.4 + multiCore * 0.6 / 4).toInt()
    }

    private fun work(iterations: Int): Double {
        var acc = 0.0
        var x = 1234567L
        for (i in 0 until iterations) {
            x = x xor (x shl 13); x = x xor (x ushr 7); x = x xor (x shl 17)
            acc += kotlin.math.sqrt((x and 0xFFFF).toDouble() + i)
        }
        return acc
    }

    private fun unitsIn(ms: Long): Long {
        val end = System.nanoTime() + ms * 1_000_000
        var units = 0L
        var sink = 0.0
        while (System.nanoTime() < end) { sink += work(20_000); units++ }
        if (sink == 42.0) println() // prevent dead-code elimination
        return units
    }

    fun run(cores: Int): Result {
        unitsIn(150) // warm-up / JIT
        val single = unitsIn(400)
        val pool = Executors.newFixedThreadPool(cores.coerceAtLeast(1))
        val futures = (0 until cores.coerceAtLeast(1)).map { pool.submit<Long> { unitsIn(500) } }
        val multi = futures.sumOf { it.get() }
        pool.shutdown(); pool.awaitTermination(2, TimeUnit.SECONDS)
        // normalise to per-second
        return Result(singleCore = (single * 1000 / 400).toInt(), multiCore = (multi * 1000 / 500).toInt())
    }
}
