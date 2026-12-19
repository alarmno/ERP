package com.aq.sanadat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aq.sanadat.database.SanadatDatabase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SanadatDatabase.getInstance(applicationContext)
        setContent { SanadatApp() }
    }
}

private data class ModuleCard(val title: String, val description: String)

@Composable
private fun SanadatApp() {
    val modules = listOf(
        ModuleCard("المبيعات والفواتير", "فواتير البيع والشراء والمرتجعات"),
        ModuleCard("المخزون والمستودعات", "أرصدة وحركات مستقلة لكل مستودع"),
        ModuleCard("الحسابات العامة", "دليل الحسابات والقيود اليومية"),
        ModuleCard("الصندوق والبنوك", "الحسابات النقدية والتحصيلات والمدفوعات"),
        ModuleCard("العملاء والموردون", "ملفات الأطراف والأرصدة"),
        ModuleCard("العملات", "أسعار الصرف وإعادة التقييم"),
        ModuleCard("التقارير", "الأستاذ وميزان المراجعة والتقارير"),
        ModuleCard("الإعدادات والصلاحيات", "الشركة والمستخدمون وسجل التدقيق")
    )
    MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF176B5B))) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                Text("سندات", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text("نظام محاسبي مبني على دفتر أستاذ مترابط", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp, bottom = 22.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(modules) { module ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text(module.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(module.description, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
