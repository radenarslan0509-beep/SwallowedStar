package com.swallowedstar.game

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import kotlin.random.Random

class GameVM(app: Application) : AndroidViewModel(app) {
    private val sp = app.getSharedPreferences("save", Context.MODE_PRIVATE)
    var s by mutableStateOf(readSave())
    var battle by mutableStateOf<Battle?>(null)
    var msg by mutableStateOf("")
    var tab by mutableStateOf(0)

    private fun readSave(): P = try {
        sp.getString("p", null)?.let { P.fromJson(it) } ?: P()
    } catch (e: Exception) { P() }

    fun save() { sp.edit().putString("p", s.toJson()).apply() }
    private fun upd(p: P) { s = p; save() }
    fun manualSave() { save(); msg = "Progres disimpan." }
    fun loadGame() { s = readSave(); battle = null; msg = "Progres dimuat." }
    fun newGame() { upd(P(name = s.name)); battle = null; msg = "Game baru dimulai." }
    fun rename(n: String) { upd(s.copy(name = n.take(20))) }

    private fun inBattle(): Boolean {
        val b = battle
        if (b != null && !b.over) { msg = "Selesaikan pertarungan dulu."; return true }
        return false
    }
    private fun add(m: Map<String, Int>, id: String, n: Int) = m + (id to ((m[id] ?: 0) + n))
    private fun dec(m: Map<String, Int>, id: String): Map<String, Int> {
        val n = (m[id] ?: 0) - 1
        return if (n <= 0) m - id else m + (id to n)
    }
    private fun dmg(a: Int, d: Int) = maxOf(1, (a * (0.85 + Random.nextDouble() * 0.3) - d * 0.6).toInt())

    private fun gainXp(p0: P, x: Int): P {
        var p = p0.copy(xp = p0.xp + x)
        while (p.xp >= p.level * 50) {
            p = p.copy(
                xp = p.xp - p.level * 50, level = p.level + 1, str = p.str + 1, spd = p.spd + 1,
                ref = p.ref + 1, end = p.end + 1, mind = p.mind + 1, spirit = p.spirit + 1
            )
            p = p.copy(hp = p.maxHp)
            msg = "Naik ke level ${p.level}!"
        }
        return p
    }

    fun train(stat: String) {
        if (inBattle()) return
        if (s.energy < 20) { msg = "Energi kurang (butuh 20). Istirahat dulu."; return }
        val g = 1 + Random.nextInt(0, 1 + s.pot / 20)
        var p = when (stat) {
            "str" -> s.copy(str = s.str + g)
            "spd" -> s.copy(spd = s.spd + g)
            "ref" -> s.copy(ref = s.ref + g)
            "end" -> s.copy(end = s.end + g)
            "mind" -> s.copy(mind = s.mind + g)
            else -> s.copy(spirit = s.spirit + g)
        }
        p = p.copy(energy = s.energy - 20)
        var note = "Latihan $stat +$g."
        if (Random.nextFloat() < 0.1f) { p = p.copy(hp = maxOf(1, p.hp - 10)); note += " Cedera ringan (-10 HP)." }
        msg = note
        upd(gainXp(p, 8))
    }

    fun rest() {
        if (inBattle()) return
        val cost = minOf(5, s.gold)
        upd(s.copy(day = s.day + 1, hp = s.maxHp, energy = 100, gold = s.gold - cost))
        msg = "Hari ${s.day}: istirahat penuh (-$cost gold untuk makan)."
    }

    fun startHunt(m: Monster) {
        if (inBattle()) { tab = 3; return }
        if (s.energy < 15) { msg = "Energi kurang (butuh 15)."; return }
        if (s.hp < s.maxHp / 4) { msg = "HP terlalu rendah. Istirahat atau pakai serum."; return }
        upd(s.copy(energy = s.energy - 15))
        battle = Battle(m, m.hp, listOf("Kamu bertemu ${m.name}!"), emptyMap())
        msg = ""
        tab = 3
    }

    fun act(skill: String) {
        val b = battle ?: return
        if (b.over || (b.cd[skill] ?: 0) > 0) return
        var p = s
        var mhp = b.mhp
        val log = mutableListOf<String>()
        val cd = b.cd.mapValues { maxOf(0, it.value - 1) }.toMutableMap()
        var guard = false
        when (skill) {
            "strike" -> { val d = dmg(p.atk, b.m.def); mhp -= d; log += "Strike: $d damage." }
            "power" -> { val d = dmg(p.atk * 2, b.m.def); mhp -= d; cd["power"] = 3; log += "Power Strike: $d damage!" }
            "guard" -> { guard = true; cd["guard"] = 2; log += "Kamu bertahan (damage masuk turun)." }
            "potion" -> {
                if ((p.inv["potion"] ?: 0) <= 0) { msg = "Tidak ada serum."; return }
                p = p.copy(hp = minOf(p.maxHp, p.hp + 60), inv = dec(p.inv, "potion"))
                log += "Serum dipakai: +60 HP."
            }
            "flee" -> {
                val chance = (0.5 + (p.spd - b.m.spd) * 0.01).coerceIn(0.2, 0.9)
                if (Random.nextDouble() < chance) {
                    battle = b.copy(log = b.log + "Kamu berhasil kabur.", over = true, won = false)
                    return
                }
                log += "Gagal kabur!"
            }
        }
        if (mhp <= 0) {
            val n = if (Random.nextFloat() < 0.7f) Random.nextInt(1, 3) else 0
            val inv = if (n > 0) add(p.inv, b.m.drop, n) else p.inv
            msg = ""
            p = gainXp(p.copy(gold = p.gold + b.m.gold, inv = inv), b.m.xp)
            val dropTxt = if (n > 0) ", ${Db.item(b.m.drop).name} x$n" else ""
            log += "${b.m.name} kalah! +${b.m.gold} gold, +${b.m.xp} XP$dropTxt"
            upd(p)
            battle = b.copy(mhp = 0, log = b.log + log, cd = cd, over = true, won = true)
            return
        }
        val dodge = (p.ref * 0.01 + (p.spd - b.m.spd) * 0.005).coerceIn(0.05, 0.45)
        if (Random.nextDouble() < dodge) {
            log += "Kamu menghindari serangan ${b.m.name}!"
        } else {
            var d = dmg(b.m.atk, p.def)
            if (guard) d = maxOf(1, (d * 0.4).toInt())
            p = p.copy(hp = maxOf(0, p.hp - d))
            log += "${b.m.name} menyerang: $d damage."
        }
        if (p.hp <= 0) {
            p = p.copy(hp = 1, gold = p.gold * 3 / 4, day = p.day + 1)
            log += "Kamu kalah... kehilangan 25% gold dan terluka parah."
            upd(p)
            battle = b.copy(mhp = mhp, log = b.log + log, cd = cd, over = true, won = false)
            return
        }
        upd(p)
        battle = b.copy(mhp = mhp, log = b.log + log, cd = cd)
    }

    fun closeBattle() { battle = null }

    fun buy(id: String) {
        val i = Db.item(id)
        if (s.gold < i.price) { msg = "Gold kurang."; return }
        upd(s.copy(gold = s.gold - i.price, inv = add(s.inv, id, 1)))
        msg = "Membeli ${i.name}."
    }

    fun sell(id: String) {
        if ((s.inv[id] ?: 0) <= 0) return
        val i = Db.item(id)
        upd(s.copy(gold = s.gold + i.price / 2, inv = dec(s.inv, id)))
        msg = "Menjual ${i.name} (+${i.price / 2} gold)."
    }

    fun usePotion() {
        if (inBattle()) return
        if ((s.inv["potion"] ?: 0) <= 0) { msg = "Tidak ada serum."; return }
        upd(s.copy(hp = minOf(s.maxHp, s.hp + 60), inv = dec(s.inv, "potion")))
        msg = "Serum dipakai: +60 HP."
    }

    fun equip(id: String) {
        if (inBattle()) return
        if ((s.inv[id] ?: 0) <= 0) return
        val i = Db.item(id)
        var inv = dec(s.inv, id)
        val old = if (i.type == "weapon") s.weapon else s.armor
        if (old.isNotEmpty()) inv = add(inv, old, 1)
        upd(if (i.type == "weapon") s.copy(inv = inv, weapon = id) else s.copy(inv = inv, armor = id))
        msg = "${i.name} dipasang."
    }

    fun breakthrough() {
        if (inBattle()) return
        if (s.realm >= REALMS.size - 1) { msg = "Realm tertinggi di versi ini."; return }
        val r = s.realm + 1
        val needLv = r * 5
        val gold = 150 * r * r
        val cores = r * 2
        if (s.level < needLv) { msg = "Butuh level $needLv."; return }
        if (s.gold < gold || (s.inv["core"] ?: 0) < cores) { msg = "Butuh $gold gold dan $cores Beast Core."; return }
        var inv = s.inv
        repeat(cores) { inv = dec(inv, "core") }
        if (Random.nextInt(100) < minOf(95, 60 + s.pot / 2)) {
            val n = s.copy(
                realm = r, gold = s.gold - gold, inv = inv, str = s.str + 5, spd = s.spd + 5,
                ref = s.ref + 5, end = s.end + 5, mind = s.mind + 5, spirit = s.spirit + 5, pot = s.pot + 5
            )
            upd(n.copy(hp = n.maxHp))
            msg = "Breakthrough berhasil! Realm: ${REALMS[r]}."
        } else {
            upd(s.copy(inv = inv, hp = maxOf(1, s.hp / 2)))
            msg = "Breakthrough gagal! Beast Core hilang dan kamu terluka."
        }
    }
}
