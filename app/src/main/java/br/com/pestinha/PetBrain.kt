package br.com.pestinha

import android.content.Context

class PetBrain(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("python_brain", Context.MODE_PRIVATE)
    var hunger = prefs.getFloat("hunger", 80f)
    var energy = prefs.getFloat("energy", 90f)
    var joy = prefs.getFloat("joy", 70f)
    var love = prefs.getFloat("love", 60f)
    var trust = prefs.getFloat("trust", 50f)
    var sleeping = prefs.getBoolean("sleeping", false)
    private var last = prefs.getLong("last", System.currentTimeMillis())
    private var surpriseUntil = 0L

    private fun fix(v: Float): Float = if (v < 0f) 0f else if (v > 100f) 100f else v

    private fun save() {
        prefs.edit().putFloat("hunger", hunger).putFloat("energy", energy).putFloat("joy", joy)
            .putFloat("love", love).putFloat("trust", trust).putBoolean("sleeping", sleeping)
            .putLong("last", last).apply()
    }

    fun tick() {
        val now = System.currentTimeMillis()
        var minutes = (now - last) / 60000f
        if (minutes > 720f) minutes = 720f
        last = now
        if (minutes <= 0f) return
        if (sleeping) {
            energy += 1.2f * minutes
            hunger -= 0.1f * minutes
            joy -= 0.05f * minutes
        } else {
            hunger -= 0.35f * minutes
            joy -= 0.25f * minutes
            love -= 0.1f * minutes
            energy -= 0.15f * minutes
        }
        if (love < 20f) trust -= 0.05f * minutes
        if (energy < 8f) sleeping = true
        if (sleeping && energy >= 95f) sleeping = false
        hunger = fix(hunger); energy = fix(energy); joy = fix(joy); love = fix(love); trust = fix(trust)
        save()
    }

    fun feed() {
        sleeping = false
        hunger = fix(hunger + 35f); trust = fix(trust + 1f); love = fix(love + 3f)
        surpriseUntil = System.currentTimeMillis() + 3000L
        save()
    }

    fun pet() {
        if (sleeping) {
            sleeping = false
            trust = fix(trust - 3f); love = fix(love - 2f)
        } else {
            love = fix(love + 12f); trust = fix(trust + 2f); joy = fix(joy + 5f)
        }
        save()
    }

    fun play() {
        joy = fix(joy + 30f); energy = fix(energy - 8f); love = fix(love + 4f); trust = fix(trust + 1f)
        save()
    }

    fun talk() {
        love = fix(love + 3f); joy = fix(joy + 5f)
        save()
    }

    fun toggleSleep() {
        sleeping = !sleeping
        save()
    }

    fun mood(): Int {
        if (sleeping) return 4
        if (System.currentTimeMillis() < surpriseUntil) return 5
        if (trust < 25f) return 2
        if (hunger < 20f) return 1
        if (energy < 25f) return 4
        if (joy < 20f) return 3
        return if ((hunger + joy + love + energy) / 4f > 55f) 0 else 3
    }

    fun icon(): String {
        if (sleeping) return "💤"
        if (hunger < 25f) return "🍖"
        if (love < 20f) return "💔"
        if (joy < 20f) return "🥱"
        if (love > 75f) return "❤"
        return ""
    }

    fun describe(): String {
        val p = mutableListOf<String>()
        p.add(if (sleeping) "dormindo" else if (energy < 25f) "morrendo de sono" else if (energy < 55f) "meio cansado" else "cheio de energia")
        p.add(if (hunger < 25f) "com muita fome" else if (hunger < 55f) "meio com fome" else "de barriga cheia")
        p.add(if (joy < 25f) "entediado" else if (joy < 55f) "sem muito o que fazer" else "se divertindo")
        p.add(if (love < 25f) "carente, sentindo falta do dono" else if (love > 70f) "apegado ao dono" else "de boa com o dono")
        if (trust < 30f) p.add("desconfiado e ranzinza") else if (trust > 70f) p.add("confiante")
        return p.joinToString(", ")
    }
}
