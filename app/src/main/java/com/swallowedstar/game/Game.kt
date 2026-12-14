package com.swallowedstar.game

import org.json.JSONObject

val REALMS = listOf("Quasi-Martial Artist", "Warrior", "Fighter", "Warlord")

data class Monster(
    val id: String, val name: String, val rank: Int, val hp: Int, val atk: Int, val def: Int,
    val spd: Int, val gold: Int, val xp: Int, val drop: String, val area: Int
)

data class Item(val id: String, val name: String, val type: String, val power: Int, val price: Int)

object Db {
    val items = listOf(
        Item("potion", "Healing Serum", "potion", 60, 30),
        Item("fang", "Wolf Fang", "mat", 0, 12),
        Item("core", "Beast Core", "mat", 0, 60),
        Item("shard", "Golem Shard", "mat", 0, 45),
        Item("blade1", "Steel Blade", "weapon", 8, 120),
        Item("blade2", "Alloy Saber", "weapon", 20, 500),
        Item("armor1", "Hide Vest", "armor", 6, 100),
        Item("armor2", "Alloy Plate", "armor", 16, 450)
    )
    fun item(id: String) = items.first { it.id == id }

    val areas = listOf("Slum Outskirts", "Monster Forest", "Ancient Ruins", "Danger Zone")
    val areaRealm = listOf(0, 0, 1, 2)

    val monsters = listOf(
        Monster("rat", "Mutant Rat", 1, 40, 8, 2, 6, 10, 12, "fang", 0),
        Monster("hound", "Scrap Hound", 1, 60, 11, 4, 8, 16, 18, "fang", 0),
        Monster("wolf", "Ironfang Wolf", 2, 110, 18, 8, 14, 30, 35, "fang", 1),
        Monster("vine", "Venom Vine", 2, 150, 22, 10, 6, 40, 45, "core", 1),
        Monster("golem", "Stone Golem", 3, 300, 34, 24, 5, 90, 100, "shard", 2),
        Monster("stalker", "Ruin Stalker", 3, 240, 42, 16, 20, 110, 120, "core", 2),
        Monster("drake", "Abyss Drake", 4, 700, 70, 40, 25, 300, 300, "core", 3)
    )
}

data class P(
    val name: String = "Lin Yao", val day: Int = 0, val level: Int = 1, val xp: Int = 0,
    val realm: Int = 0, val str: Int = 10, val spd: Int = 10, val ref: Int = 10, val end: Int = 10,
    val mind: Int = 10, val spirit: Int = 10, val pot: Int = 20, val hp: Int = 140,
    val energy: Int = 100, val gold: Int = 60,
    val inv: Map<String, Int> = mapOf("potion" to 2),
    val weapon: String = "", val armor: String = ""
) {
    val maxHp get() = 50 + end * 8 + level * 10
    val age get() = 18 + day / 365
    val atk get() = str * 2 + (if (weapon.isEmpty()) 0 else Db.item(weapon).power)
    val def get() = end + (if (armor.isEmpty()) 0 else Db.item(armor).power)

    fun toJson(): String = JSONObject().apply {
        put("name", name); put("day", day); put("level", level); put("xp", xp); put("realm", realm)
        put("str", str); put("spd", spd); put("ref", ref); put("end", end); put("mind", mind)
        put("spirit", spirit); put("pot", pot); put("hp", hp); put("energy", energy)
        put("gold", gold); put("weapon", weapon); put("armor", armor)
        put("inv", JSONObject(inv as Map<*, *>))
    }.toString()

    companion object {
        fun fromJson(t: String): P {
            val o = JSONObject(t)
            val m = mutableMapOf<String, Int>()
            val iv = o.getJSONObject("inv")
            iv.keys().forEach { k -> m[k] = iv.getInt(k) }
            return P(
                name = o.optString("name", "Lin Yao"), day = o.optInt("day"), level = o.optInt("level", 1),
                xp = o.optInt("xp"), realm = o.optInt("realm"), str = o.optInt("str", 10),
                spd = o.optInt("spd", 10), ref = o.optInt("ref", 10), end = o.optInt("end", 10),
                mind = o.optInt("mind", 10), spirit = o.optInt("spirit", 10), pot = o.optInt("pot", 20),
                hp = o.optInt("hp", 140), energy = o.optInt("energy", 100), gold = o.optInt("gold", 60),
                inv = m, weapon = o.optString("weapon", ""), armor = o.optString("armor", "")
            )
        }
    }
}

data class Battle(
    val m: Monster, val mhp: Int, val log: List<String>, val cd: Map<String, Int>,
    val over: Boolean = false, val won: Boolean = false
)
