package ru.navigator.shared.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.navigator.shared.domain.model.DemoData
import ru.navigator.shared.domain.model.GeoPoint
import ru.navigator.shared.domain.model.MapTheme
import ru.navigator.shared.map.LocalNvOfflineMaps
import ru.navigator.shared.map.NvMapCamera
import ru.navigator.shared.map.NvMapConfig
import ru.navigator.shared.map.NvMapSurface
import ru.navigator.shared.map.OfflineArea
import ru.navigator.shared.map.OfflineAreaStatus
import ru.navigator.shared.ui.components.NvTestTags
import ru.navigator.shared.ui.theme.NavigatorColors

@Composable
fun OfflineMapsScreen(onBack: () -> Unit, initialCamera: NvMapCamera, modifier: Modifier = Modifier) {
    val manager = LocalNvOfflineMaps.current
    val areas by manager?.areas?.collectAsState() ?: remember { mutableStateOf(emptyList()) }
    val online by manager?.isOnline?.collectAsState() ?: remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selectedName by remember { mutableStateOf("Текущая область") }
    var camera by remember { mutableStateOf(initialCamera) }
    var visibleCamera by remember { mutableStateOf(camera) }

    Column(modifier.fillMaxSize().background(NavigatorColors.SurfaceBase)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText("‹   Назад", Modifier.clickable(onClick = onBack), style = TextStyle(fontSize = 16.sp, color = NavigatorColors.TextPrimary))
            BasicText("Офлайн-карты", Modifier.padding(start = 20.dp), style = TextStyle(fontSize = 20.sp, color = NavigatorColors.TextPrimary))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            BasicText("Область загрузки", style = TextStyle(fontSize = 16.sp, color = NavigatorColors.TextPrimary))
            Box(Modifier.fillMaxWidth().height(220.dp).padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(NavigatorColors.SurfaceCard)) {
                NvMapSurface(
                    config = NvMapConfig(),
                    theme = MapTheme.Day,
                    camera = camera,
                    modifier = Modifier.fillMaxSize(),
                    onCameraChange = { visibleCamera = it },
                    fallback = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            BasicText("Карта загрузится при подключении к сети", style = TextStyle(color = NavigatorColors.TextSecondary))
                        }
                    },
                )
                BasicText("⌖", Modifier.align(Alignment.Center), style = TextStyle(fontSize = 28.sp, color = NavigatorColors.BrandPrimary))
            }
            BasicText("Перемещайте карту и меняйте масштаб, чтобы уточнить границы.", Modifier.padding(top = 8.dp), style = TextStyle(fontSize = 13.sp, color = NavigatorColors.TextSecondary))
            BasicText("Поиск места", Modifier.padding(top = 16.dp), style = TextStyle(fontSize = 16.sp, color = NavigatorColors.TextPrimary))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).background(NavigatorColors.SurfaceCard).padding(12.dp).testTag(NvTestTags.OfflineSearch),
                textStyle = TextStyle(fontSize = 15.sp, color = NavigatorColors.TextPrimary),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        BasicText("Москва, улица или место", style = TextStyle(color = NavigatorColors.TextSecondary))
                    }
                    inner()
                },
            )
            DemoData.searchablePlaces.filter {
                query.isNotBlank() && (it.title.contains(query, true) || it.subtitle.contains(query, true))
            }
                .forEach { place ->
                    BasicText(
                        "${place.title} · ${place.subtitle}",
                        Modifier.fillMaxWidth().clickable {
                            selectedName = place.title
                            camera = NvMapCamera(place.point, 12.0, requestId = camera.requestId + 1)
                        }.padding(vertical = 10.dp).testTag(NvTestTags.OfflinePlaceResult),
                        style = TextStyle(color = NavigatorColors.TextPrimary),
                    )
                }
            BasicText("Выбрано: $selectedName · zoom ${visibleCamera.zoom.toInt()}", Modifier.padding(top = 10.dp), style = TextStyle(fontSize = 13.sp, color = NavigatorColors.TextSecondary))
            BasicText(
                if (online) "Скачать дневную и ночную карты (zoom 8–16)" else "Подключитесь к интернету, чтобы скачать карты",
                Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(10.dp)).background(if (online) NavigatorColors.BrandPrimary else NavigatorColors.SurfaceCard)
                    .clickable(enabled = online && manager != null) {
                        val span = 0.12 / (visibleCamera.zoom / 10.0)
                        manager?.download(selectedName, GeoPoint(visibleCamera.center.lat - span, visibleCamera.center.lon - span), GeoPoint(visibleCamera.center.lat + span, visibleCamera.center.lon + span))
                    }.padding(14.dp).testTag(NvTestTags.OfflineDownload),
                style = TextStyle(color = NavigatorColors.TextPrimary),
            )
            BasicText("Сохранённые области", Modifier.padding(top = 22.dp, bottom = 8.dp), style = TextStyle(fontSize = 16.sp, color = NavigatorColors.TextPrimary))
            areas.forEach { area -> OfflineAreaRow(area, manager) }
        }
    }
}

@Composable
private fun OfflineAreaRow(area: OfflineArea, manager: ru.navigator.shared.map.NvOfflineMaps?) {
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(12.dp)).background(NavigatorColors.SurfaceCard).padding(12.dp)) {
        BasicText(area.name, style = TextStyle(fontSize = 15.sp, color = NavigatorColors.TextPrimary))
        val status = when (area.status) {
            OfflineAreaStatus.Complete -> "Готово"
            OfflineAreaStatus.Paused -> "Пауза"
            OfflineAreaStatus.Error -> area.error ?: "Ошибка"
            OfflineAreaStatus.Downloading -> "Загрузка"
        }
        BasicText(
            "Дневная + ночная · ${(area.progress * 100).toInt()}% · $status",
            Modifier.padding(top = 5.dp),
            style = TextStyle(fontSize = 13.sp, color = NavigatorColors.TextSecondary),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(top = 8.dp)) {
            if (area.status == OfflineAreaStatus.Paused || area.status == OfflineAreaStatus.Error) {
                BasicText(
                    "Продолжить",
                    Modifier.clickable { manager?.resume(area.id) }.testTag(NvTestTags.OfflineResume),
                    style = TextStyle(color = NavigatorColors.BrandPrimary),
                )
            } else if (area.status == OfflineAreaStatus.Downloading) {
                BasicText(
                    "Пауза",
                    Modifier.clickable { manager?.pause(area.id) }.testTag(NvTestTags.OfflinePause),
                    style = TextStyle(color = NavigatorColors.BrandPrimary),
                )
            }
            BasicText("Удалить", Modifier.clickable { manager?.delete(area.id) }.testTag(NvTestTags.OfflineDelete), style = TextStyle(color = NavigatorColors.StatusError))
        }
    }
}
