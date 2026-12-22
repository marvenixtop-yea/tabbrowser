package com.minimacro.app
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class MacroStep(val x: Float, val y: Float, val delayMs: Long)
object MacroStore {
    private fun file(ctx: Context) = File(ctx.filesDir, "macro.json")
    fun save(ctx: Context, steps: List<MacroStep>) {
        val arr = JSONArray()
        steps.forEach { arr.put(JSONObject().put("x", it.x).put("y", it.y).put("delayMs", it.delayMs)) }
        file(ctx).writeText(arr.toString())
    }
    fun load(ctx: Context): MutableList<MacroStep> {
        val f = file(ctx); if (!f.exists()) return mutableListOf()
        val arr = JSONArray(f.readText()); val out = mutableListOf<MacroStep>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(MacroStep(o.getDouble("x").toFloat(), o.getDouble("y").toFloat(), o.getLong("delayMs")))
        }
        return out
    }
}
