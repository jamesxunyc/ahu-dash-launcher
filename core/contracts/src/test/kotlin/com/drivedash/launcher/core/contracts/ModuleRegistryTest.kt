package com.drivedash.launcher.core.contracts

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ModuleRegistryTest {
  private class FakeModule(
    override val id: String,
    override val defaultOrder: Int,
    override val enabledByDefault: Boolean = true,
  ) : DashboardModule {
    override val title: String = id
    override val subtitle: String = id
    override val category: ModuleCategory = ModuleCategory.DRIVING
    override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID

    @Composable
    override fun Content(context: DashboardContext, modifier: Modifier) = Unit
  }

  private class FakeExtension(
    override val id: String,
    override val enabledByDefault: Boolean = true,
  ) : DockExtension {
    override val title: String = id
    override val subtitle: String = id
    override val category: ModuleCategory = ModuleCategory.MEDIA

    @Composable
    override fun IconContent(modifier: Modifier) = Unit

    @Composable
    override fun PanelContent(context: DashboardContext, onClose: () -> Unit, modifier: Modifier) = Unit
  }

  @Test
  fun modules_areSortedByDefaultOrderAndFilteredByEnabledIds() {
    val registry = ModuleRegistry()
    registry.registerModule(FakeModule(id = "weather", defaultOrder = 20))
    registry.registerModule(FakeModule(id = "speed", defaultOrder = 0))
    registry.registerModule(FakeModule(id = "obd2", defaultOrder = 40, enabledByDefault = false))

    assertEquals(listOf("speed", "weather", "obd2"), registry.allModules().map { it.id })
    assertEquals(setOf("weather", "speed"), registry.defaultEnabledModuleIds())
    assertEquals(listOf("speed", "weather"), registry.enabledModules(setOf("speed", "weather")).map { it.id })
    assertNotNull(registry.findModule("obd2"))
    assertNull(registry.findModule("missing"))
  }

  @Test
  fun extensions_supportLookupAndFiltering() {
    val registry = ModuleRegistry()
    registry.registerExtension(FakeExtension("mp3", enabledByDefault = true))
    registry.registerExtension(FakeExtension("radio", enabledByDefault = true))
    registry.registerExtension(FakeExtension("phone", enabledByDefault = false))

    assertEquals(listOf("mp3", "radio", "phone"), registry.allExtensions().map { it.id })
    assertEquals(setOf("mp3", "radio"), registry.defaultEnabledExtensionIds())
    assertEquals(listOf("radio"), registry.enabledExtensions(setOf("radio")).map { it.id })
    assertNotNull(registry.findExtension("phone"))
    assertNull(registry.findExtension("navigation"))
  }
}
