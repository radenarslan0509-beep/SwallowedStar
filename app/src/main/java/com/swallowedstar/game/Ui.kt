package com.swallowedstar.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Cyan = Color(0xFF00E5FF)
val Bg = Color(0xFF03070F)
val PanelBg = Color(0xFF0A1A2F)

@Composable
fun GameApp(vm: GameVM) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Cyan, onPrimary = Color.Black, background = Bg,
            surface = PanelBg, onSurface = Color(0xFFD6F6FF)
        )
    ) {
        val names = listOf("Home", "Character", "Map", "Battle", "Inventory")
        val icons = listOf("H", "C", "M", "B", "I")
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF06101F)) {
                    names.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = vm.tab == i, onClick = { vm.tab = i },
                            icon = { Text(icons[i]) }, label = { Text(t, fontSize = 10.sp) }
                        )
                    }
                }
            }
        ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize().padding(12.dp)) {
                if (vm.msg.isNotEmpty()) {
                    Text(vm.msg, color = Cyan, modifier = Modifier.fillMaxWidth().background(PanelBg).padding(8.dp))
                    Spacer(Modifier.height(8.dp))
                }
                Box(Modifier.weight(1f)) {
                    when (vm.tab) {
                        0 -> HomeScreen(vm)
                        1 -> CharacterScreen(vm)
                        2 -> MapScreen(vm)
                        3 -> BattleScreen(vm)
                        else -> InventoryScreen(vm)
                    }
                }
            }
        }
    }
}

@Composable
fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PanelBg.copy(alpha = 0.8f)),
        border = BorderStroke(1.dp, Cyan.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Cyan, fontSize = 13.sp)
            content()
        }
    }
}

@Composable
fun Bar(label: String, v: Int, max: Int, color: Color = Cyan) {
    Text("$label  $v / $max", fontSize = 12.sp)
    LinearProgressIndicator(
        progress = { (v.toFloat() / maxOf(1, max)).coerceIn(0f, 1f) },
        color = color, modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun RowScope.Btn(t: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) {
        Text(t, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
fun Scroll(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), content = content)
}

@Composable
fun HomeScreen(vm: GameVM) {
    val s = vm.s
    var confirm by remember { mutableStateOf(false) }
    Scroll {
        Panel("STATUS") {
            Text("${s.name}  |  Umur ${s.age}  |  Hari ${s.day}")
            Text("${REALMS[s.realm]}  |  Level ${s.level}  |  Gold ${s.gold}")
            Bar("HP", s.hp, s.maxHp, Color(0xFFFF5252))
            Bar("Energi", s.energy, 100)
            Bar("XP", s.xp, s.level * 50, Color(0xFF7C4DFF))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("Istirahat (-5g)") { vm.rest() }
                Btn("Simpan") { vm.manualSave() }
                Btn("Muat") { vm.loadGame() }
            }
        }
        Panel("TRAINING (20 energi, risiko cedera 10%)") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("Kekuatan") { vm.train("str") }
                Btn("Kecepatan") { vm.train("spd") }
                Btn("Refleks") { vm.train("ref") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("Daya Tahan") { vm.train("end") }
                Btn("Mental") { vm.train("mind") }
                Btn("Spiritual") { vm.train("spirit") }
            }
        }
        Panel("SISTEM") {
            OutlinedTextField(
                value = s.name, onValueChange = { vm.rename(it) },
                label = { Text("Nama karakter") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!confirm) Btn("Game Baru") { confirm = true }
                else {
                    Btn("Yakin hapus progres?") { vm.newGame(); confirm = false }
                    Btn("Batal") { confirm = false }
                }
            }
            Text("Auto-save aktif setiap aksi.", fontSize = 11.sp)
        }
    }
}

@Composable
fun CharacterScreen(vm: GameVM) {
    val s = vm.s
    val r = s.realm + 1
    Scroll {
        Panel("STATUS KARAKTER") {
            Text("${s.name} - ${REALMS[s.realm]} (Level ${s.level})")
            Text("Kekuatan Fisik: ${s.str}")
            Text("Kecepatan: ${s.spd}")
            Text("Refleks: ${s.ref}")
            Text("Daya Tahan: ${s.end}")
            Text("Kekuatan Mental: ${s.mind}")
            Text("Energi Spiritual: ${s.spirit}")
            Text("Potensi Evolusi: ${s.pot}")
            Text("Serangan: ${s.atk}  |  Pertahanan: ${s.def}  |  Max HP: ${s.maxHp}")
        }
        Panel("CULTIVATION / BREAKTHROUGH") {
            if (s.realm >= REALMS.size - 1) {
                Text("Realm tertinggi yang tersedia di versi ini.")
            } else {
                Text("Menuju: ${REALMS[r]}")
                Text("Syarat: Level ${r * 5}, ${150 * r * r} gold, ${r * 2} Beast Core")
                Text("Peluang sukses: ${minOf(95, 60 + s.pot / 2)}%. Gagal = Beast Core hilang, HP separuh.", fontSize = 11.sp)
                Row { Btn("Coba Breakthrough") { vm.breakthrough() } }
            }
        }
    }
}

@Composable
fun MapScreen(vm: GameVM) {
    Scroll {
        Db.areas.forEachIndexed { i, a ->
            val open = vm.s.realm >= Db.areaRealm[i]
            Panel(if (open) a.uppercase() else "$a (TERKUNCI)") {
                if (!open) Text("Butuh realm ${REALMS[Db.areaRealm[i]]}.")
                else Db.monsters.filter { it.area == i }.forEach { m ->
                    Text("${m.name}  Rank ${m.rank}  HP ${m.hp}  ATK ${m.atk}  DEF ${m.def}  SPD ${m.spd}", fontSize = 11.sp)
                    Row { Btn("Hunt ${m.name} (15 energi)") { vm.startHunt(m) } }
                }
            }
        }
    }
}

@Composable
fun BattleScreen(vm: GameVM) {
    val b = vm.battle
    if (b == null) {
        Panel("BATTLE") { Text("Belum ada pertarungan. Pilih target di tab Map.") }
        return
    }
    val s = vm.s
    Scroll {
        Panel("PERTARUNGAN") {
            Bar(s.name, s.hp, s.maxHp, Color(0xFFFF5252))
            Bar("${b.m.name} (Rank ${b.m.rank})", b.mhp, b.m.hp, Color(0xFFFFAB00))
        }
        Panel("LOG") { b.log.takeLast(8).forEach { Text(it, fontSize = 12.sp) } }
        if (b.over) {
            Panel(if (b.won) "MENANG" else "SELESAI") {
                Row { Btn("Kembali") { vm.closeBattle(); vm.tab = 2 } }
            }
        } else {
            Panel("AKSI") {
                val cp = b.cd["power"] ?: 0
                val cg = b.cd["guard"] ?: 0
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("Strike") { vm.act("strike") }
                    Btn(if (cp > 0) "Power ($cp)" else "Power x2", cp == 0) { vm.act("power") }
                    Btn(if (cg > 0) "Guard ($cg)" else "Guard", cg == 0) { vm.act("guard") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("Serum x${s.inv["potion"] ?: 0}", (s.inv["potion"] ?: 0) > 0) { vm.act("potion") }
                    Btn("Kabur") { vm.act("flee") }
                }
            }
        }
    }
}

@Composable
fun InventoryScreen(vm: GameVM) {
    val s = vm.s
    Scroll {
        Panel("EQUIPMENT") {
            Text("Senjata: ${if (s.weapon.isEmpty()) "-" else Db.item(s.weapon).name}")
            Text("Armor: ${if (s.armor.isEmpty()) "-" else Db.item(s.armor).name}")
            Text("Gold: ${s.gold}")
        }
        Panel("ITEM") {
            if (s.inv.isEmpty()) Text("Kosong.")
            s.inv.entries.sortedBy { it.key }.forEach { (id, n) ->
                val i = Db.item(id)
                Text("${i.name} x$n  (jual ${i.price / 2}g)", fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (i.type == "potion") Btn("Pakai") { vm.usePotion() }
                    if (i.type == "weapon" || i.type == "armor") Btn("Pasang +${i.power}") { vm.equip(id) }
                    Btn("Jual") { vm.sell(id) }
                }
            }
        }
        Panel("SHOP") {
            Db.items.filter { it.type != "mat" }.forEach { i ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i.name}${if (i.power > 0 && i.type != "potion") " +${i.power}" else ""}", Modifier.weight(2f), fontSize = 12.sp)
                    Btn("Beli ${i.price}g", s.gold >= i.price) { vm.buy(i.id) }
                }
            }
        }
    }
}
