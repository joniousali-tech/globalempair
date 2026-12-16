package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.WorldSeedCatalog
import com.example.model.PlayerProfile
import com.example.model.PublicCompany
import com.example.model.SocialRelationship
import com.example.model.WorkHistoryEntry
import com.example.model.WorldCountry
import com.example.ui.EmpireFormatters
import com.example.ui.LocalEmpireStrings
import com.example.ui.components.EmpireCard
import com.example.ui.components.MetricRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalEmpireColors

@Composable
fun CharacterAndCareerScreen(
    profile: PlayerProfile,
    countries: List<WorldCountry>,
    companies: List<PublicCompany>,
    workHistory: List<WorkHistoryEntry>,
    relationships: List<SocialRelationship>,
    busy: Boolean,
    onUpdateIdentity: (String, WorldCountry, String) -> Unit,
    onSatisfyNeed: (String, Double, Long, Long, Long) -> Unit,
    onStudyOrTrain: (String, Double, String, Long, String?, String?) -> Unit,
    onAcceptJob: (PublicCompany, String) -> Unit,
    onAddRelationship: (String, String) -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    var selectedTab by remember { mutableStateOf("LIFE") }
    var editName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var selectedCountryId by remember(profile.countryId) { mutableStateOf(profile.countryId) }
    var newContactName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = s.charTitle,
                subtitle = s.charSub
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LIFE" to s.tabLife, "EDU" to s.tabEdu, "CAREER" to s.tabCareer).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedTab == key,
                        onClick = { selectedTab = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (selectedTab) {
            "LIFE" -> {
                item {
                    EmpireCard(highlightGold = true) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
                            StatusPill(profile.empireTitle, empireColors.gold)
                        }
                        MetricRow(if (fa) "موقعیت مکانی" else "Location", "${profile.cityId}, ${profile.countryId.uppercase()} (${profile.currencyCode})")
                        MetricRow(if (fa) "سمت فعلی" else "Current Role", "${profile.occupation} @ ${profile.employerName}")
                        MetricRow(if (fa) "حقوق / چرخه" else "Salary / Cycle", EmpireFormatters.money(profile.salary / 10.0))
                        MetricRow(if (fa) "اعتبار و شهرت" else "Reputation / Credit", "${profile.reputation} • CS ${profile.creditScore}")
                        MetricRow(if (fa) "دستاوردها" else "Achievements", if (fa) "${profile.achievementsCount} باز شده" else "${profile.achievementsCount} Unlocked")
                    }
                }

                item {
                    EmpireCard {
                        Text(if (fa) "سلامت، انرژی و تغذیه" else "Health, Energy & Hunger", style = MaterialTheme.typography.titleMedium)
                        NeedMeter(if (fa) "سلامت" else "Health", profile.health, empireColors.profit)
                        NeedMeter(if (fa) "انرژی" else "Energy", profile.energy, empireColors.gold)
                        NeedMeter(if (fa) "تغذیه" else "Hunger", profile.hunger, MaterialTheme.colorScheme.tertiary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSatisfyNeed("Executive Dining", 45.0, 4L, 10L, 35L) },
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) { Text(if (fa) "رستوران ($45)" else "Dine ($45)") }
                            OutlinedButton(
                                onClick = { onSatisfyNeed("Luxury Rest", 0.0, 6L, 35L, -4L) },
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) { Text(if (fa) "استراحت (رایگان)" else "Rest (Free)") }
                            OutlinedButton(
                                onClick = { onSatisfyNeed("Private Clinic", 250.0, 30L, 12L, 0L) },
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) { Text(if (fa) "کلینیک ($250)" else "Clinic ($250)") }
                        }
                    }
                }

                item {
                    EmpireCard {
                        Text(if (fa) "هویت و تغییر کشور اقامت" else "Identity & Country Relocation", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text(if (fa) "نام مدیریتی" else "Executive Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(if (fa) "انتخاب کشور اقامت:" else "Select Country Residence:", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            countries.take(4).forEach { c ->
                                FilterChip(
                                    selected = selectedCountryId == c.id,
                                    onClick = { selectedCountryId = c.id },
                                    label = { Text(c.code) }
                                )
                            }
                        }
                        val chosen = countries.firstOrNull { it.id == selectedCountryId } ?: countries.firstOrNull()
                        if (chosen != null) {
                            Button(
                                onClick = {
                                    onUpdateIdentity(editName, chosen, chosen.cities.firstOrNull() ?: chosen.capital)
                                },
                                enabled = !busy && editName.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().testTag("save_identity_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = empireColors.gold, contentColor = Color(0xFF060913))
                            ) {
                                Text("${s.saveProfileRelocate} ${chosen.capital}")
                            }
                        }
                    }
                }
            }

            "EDU" -> {
                item {
                    EmpireCard(highlightGold = true) {
                        Text(if (fa) "مدارک و مهارت‌های کلیدی" else "Credentials & Core Attributes", style = MaterialTheme.typography.titleMedium)
                        MetricRow(if (fa) "سطح تحصیلات" else "Education", profile.educationLevel)
                        MetricRow(if (fa) "تخصص" else "Specialization", profile.specialization)
                        NeedMeter(if (fa) "مالی (${profile.skillFinance})" else "Finance (${profile.skillFinance})", profile.skillFinance, empireColors.gold)
                        NeedMeter(if (fa) "مدیریت (${profile.skillManagement})" else "Management (${profile.skillManagement})", profile.skillManagement, empireColors.profit)
                        NeedMeter(if (fa) "تجارت جهانی (${profile.skillTrade})" else "Global Trade (${profile.skillTrade})", profile.skillTrade, MaterialTheme.colorScheme.tertiary)
                        NeedMeter(if (fa) "سیاست (${profile.skillPolitics})" else "Politics (${profile.skillPolitics})", profile.skillPolitics, empireColors.silver)
                    }
                }

                item {
                    SectionHeader(if (fa) "دوره‌های دانشگاهی و مهارت" else "Skill & Degree Programs")
                }

                items(WorldSeedCatalog.educationTiers.drop(1)) { (degree, cost, gain) ->
                    EmpireCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(degree, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (fa) "+$gain مالی و مدیریت • شهریه ${EmpireFormatters.money(cost)}"
                                    else "+$gain Finance & Management • Tuition ${EmpireFormatters.money(cost)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Button(
                                onClick = { onStudyOrTrain("Completed $degree", cost, "skillFinance", gain, degree, "Corporate Strategy") },
                                enabled = !busy
                            ) { Text(s.enroll) }
                        }
                    }
                }

                item {
                    EmpireCard {
                        Text(if (fa) "کارگاه‌های تخصصی مدیران" else "Executive Workshops", style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onStudyOrTrain("Trade Logistics Seminar", 800.0, "skillTrade", 5L, null, "Global Supply Chains") },
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) { Text(if (fa) "+تجارت ($800)" else "+Trade ($800)") }
                            OutlinedButton(
                                onClick = { onStudyOrTrain("Statecraft & Policy Forum", 1200.0, "skillPolitics", 6L, null, "Macro Policy") },
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) { Text(if (fa) "+سیاست ($1.2k)" else "+Politics ($1.2k)") }
                        }
                    }
                }
            }

            "CAREER" -> {
                item {
                    SectionHeader(if (fa) "فرصت‌های شغلی جهانی (شرکت‌های NPC و بازیکنان)" else "Global Job Board (NPC & Player Corporations)")
                }

                items(companies.filter { it.openJobsCount > 0L }, key = { it.id }) { comp ->
                    val roleTitle = when (comp.industry) {
                        "Finance" -> "Portfolio Director"
                        "Technology" -> "Systems VP"
                        "Logistics" -> "Global Fleet Manager"
                        else -> "Operations Executive"
                    }
                    EmpireCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${comp.name} (${comp.ticker})", style = MaterialTheme.typography.titleSmall)
                                Text("${comp.industry} • ${comp.cityId}, ${comp.countryId.uppercase()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (fa) "حقوق پایه ${EmpireFormatters.money(comp.salaryOffered)} • ${comp.openJobsCount} فرصت باز"
                                    else "Base Salary ${EmpireFormatters.money(comp.salaryOffered)} • ${comp.openJobsCount} Open",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = empireColors.profit
                                )
                            }
                            Button(
                                onClick = { onAcceptJob(comp, roleTitle) },
                                enabled = !busy
                            ) { Text(s.acceptJob) }
                        }
                    }
                }

                item {
                    SectionHeader(if (fa) "خانواده و شبکه استراتژیک" else "Family & Strategic Network")
                    Spacer(Modifier.height(6.dp))
                    EmpireCard {
                        OutlinedTextField(
                            value = newContactName,
                            onValueChange = { newContactName = it },
                            label = { Text(if (fa) "افزودن نام شریک / مربی / خانواده" else "Add Ally / Mentor / Partner Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onAddRelationship(newContactName, "PARTNER")
                                    newContactName = ""
                                },
                                enabled = !busy && newContactName.isNotBlank()
                            ) { Text(if (fa) "افزودن شریک" else "Add Partner") }
                            OutlinedButton(
                                onClick = {
                                    onAddRelationship(newContactName, "FAMILY")
                                    newContactName = ""
                                },
                                enabled = !busy && newContactName.isNotBlank()
                            ) { Text(if (fa) "افزودن خانواده" else "Add Family") }
                        }
                    }
                }

                items(relationships, key = { it.id }) { rel ->
                    EmpireCard {
                        MetricRow("${rel.personName} (${rel.relationType})", if (fa) "اعتماد ${rel.trustLevel}%" else "Trust ${rel.trustLevel}%", empireColors.gold)
                    }
                }

                if (workHistory.isNotEmpty()) {
                    item { SectionHeader(if (fa) "سوابق کاری" else "Work History") }
                    items(workHistory, key = { it.id }) { wh ->
                        EmpireCard {
                            MetricRow("${wh.roleTitle} @ ${wh.companyName}", EmpireFormatters.money(wh.salary))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NeedMeter(label: String, value: Long, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("${value.coerceIn(0, 100)}%", style = MaterialTheme.typography.labelMedium, color = color)
        }
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = color
        )
    }
}
