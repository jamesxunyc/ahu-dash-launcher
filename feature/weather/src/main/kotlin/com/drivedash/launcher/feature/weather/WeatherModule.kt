package com.drivedash.launcher.feature.weather

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.UnitConversions
import com.drivedash.launcher.core.contracts.WeatherCondition
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.MetricTile
import com.drivedash.launcher.core.designsystem.tabular

class WeatherModule : DashboardModule {
  override val id: String = "weather"
  override val title: String = "Weather"
  override val subtitle: String = "Keyless Open-Meteo local weather with offline cache"
  override val category: ModuleCategory = ModuleCategory.ENVIRONMENT
  override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
  override val defaultOrder: Int = 20
  override val enabledByDefault: Boolean = false

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    WeatherCard(context = context, modifier = modifier)
  }
}

@Composable
private fun WeatherCard(
  context: DashboardContext,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val strings = DriveDashTheme.strings
  val weather = context.telemetry.weather
  val unit = context.unitSystem
  val tempUnit = UnitConversions.temperatureUnitLabel(unit)
  val speedUnit = UnitConversions.speedUnitLabel(unit)
  val tempC = weather.temperatureCelsius

  val (badgeText, badgeColor) = when {
    weather.isSimulated -> strings.sim to colors.warning
    weather.isCached && tempC != null -> strings.cached to colors.warning
    tempC != null -> strings.live to colors.success
    else -> strings.wait to colors.textMuted
  }

  val iconVector = weatherIcon(weather.condition, weather.isDay)
  val conditionTint = when (weather.condition) {
    WeatherCondition.CLEAR -> if (weather.isDay) colors.secondary else colors.accentIndigo
    WeatherCondition.PARTLY_CLOUDY -> colors.secondary
    WeatherCondition.THUNDERSTORM -> colors.danger
    WeatherCondition.SNOW -> Color(0xFF7DD3FC)
    else -> colors.primary
  }

  CockpitCard(
    title = strings.weatherTitle,
    badgeText = badgeText,
    badgeColor = badgeColor,
    headerIcon = iconVector,
    accentTint = conditionTint,
    headerTrailing = {
      IconButton(
        onClick = { context.actions.onRefreshWeather() },
        enabled = !weather.isLoading,
        modifier = Modifier.size(44.dp),
      ) {
        if (weather.isLoading) {
          CircularProgressIndicator(
            strokeWidth = 2.dp,
            color = conditionTint,
            modifier = Modifier.size(20.dp),
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = strings.refresh,
            tint = colors.textSecondary,
          )
        }
      }
    },
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      if (tempC != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = Modifier
              .size(62.dp)
              .clip(CircleShape)
              .background(
                brush = Brush.radialGradient(
                  colors = listOf(conditionTint.copy(alpha = 0.28f), Color.Transparent),
                ),
              ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = iconVector,
              contentDescription = strings.weatherConditionLabel(weather.condition),
              tint = conditionTint,
              modifier = Modifier.size(42.dp),
            )
          }
          Column {
            Row(verticalAlignment = Alignment.Top) {
              Text(
                text = UnitConversions.formatTemperature(tempC, unit),
                style = MaterialTheme.typography.displayMedium.copy(
                  fontSize = 46.sp,
                  fontWeight = FontWeight.Bold,
                ).tabular(),
                color = colors.textPrimary,
                maxLines = 1,
              )
              Text(
                text = tempUnit,
                style = MaterialTheme.typography.titleMedium,
                color = conditionTint,
                modifier = Modifier.padding(top = 6.dp, start = 2.dp),
              )
            }
            Text(
              text = weather.errorMessage ?: strings.weatherConditionLabel(weather.condition),
              style = MaterialTheme.typography.bodyMedium,
              color = if (weather.errorMessage != null) colors.warning else colors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      } else {
        Column(
          verticalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier.padding(vertical = 8.dp),
        ) {
          Text(
            text = "--$tempUnit",
            style = MaterialTheme.typography.displayMedium.tabular(),
            color = colors.textMuted,
          )
          Text(
            text = weather.errorMessage ?: strings.weatherAwaitingGps,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.weight(1f, fill = false))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MetricTile(
          label = strings.weatherFeels,
          value = weather.feelsLikeCelsius?.let { UnitConversions.formatTemperature(it, unit) } ?: "--",
          unit = tempUnit,
          modifier = Modifier.weight(1f),
        )
        MetricTile(
          label = strings.weatherWind,
          value = weather.windSpeedMps?.let { UnitConversions.formatSpeed(it, unit) } ?: "--",
          unit = speedUnit,
          modifier = Modifier.weight(1f),
        )
        MetricTile(
          label = strings.weatherHumidity,
          value = weather.humidityPercent?.toString() ?: "--",
          unit = "%",
          valueColor = conditionTint,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

private fun weatherIcon(condition: WeatherCondition, isDay: Boolean): ImageVector = when (condition) {
  WeatherCondition.CLEAR -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
  WeatherCondition.PARTLY_CLOUDY -> Icons.Rounded.WbCloudy
  WeatherCondition.CLOUDY -> Icons.Rounded.Cloud
  WeatherCondition.FOG -> Icons.Rounded.Dehaze
  WeatherCondition.DRIZZLE -> Icons.Rounded.Grain
  WeatherCondition.RAIN -> Icons.Rounded.WaterDrop
  WeatherCondition.SNOW -> Icons.Rounded.AcUnit
  WeatherCondition.THUNDERSTORM -> Icons.Rounded.Thunderstorm
  WeatherCondition.UNKNOWN -> Icons.Rounded.Cloud
}
