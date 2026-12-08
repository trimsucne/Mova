package co.edu.unal.dadm.mova.presentation.components

import android.content.Context
import android.graphics.Color as AColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

data class OsmMarker(val lat: Double, val lng: Double, val title: String?)

private fun initOsm(context: Context) {
    val cfg = Configuration.getInstance()
    cfg.userAgentValue = context.packageName
    // Cache en almacenamiento privado: no requiere permisos de almacenamiento.
    cfg.osmdroidBasePath = context.filesDir.resolve("osmdroid")
    cfg.osmdroidTileCache = context.cacheDir.resolve("osmdroid_tiles")
}

/**
 * Mapa OpenStreetMap (osmdroid). No necesita API key, a diferencia de Google Maps,
 * asi que siempre dibuja tiles. Centra en [center] cuando cambia.
 */
@Composable
fun OsmMap(
    modifier: Modifier = Modifier,
    center: GeoPoint,
    zoom: Double,
    polyline: List<GeoPoint> = emptyList(),
    markers: List<OsmMarker> = emptyList(),
    showMyLocation: Boolean = false
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember {
        initOsm(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(zoom)
            controller.setCenter(center)
        }
    }
    val myLocation = remember(mapView) { MyLocationNewOverlay(GpsMyLocationProvider(context), mapView) }
    DisposableEffect(showMyLocation, myLocation) {
        if (showMyLocation) myLocation.enableMyLocation()
        onDispose { myLocation.disableMyLocation() }
    }
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }
    AndroidView(modifier = modifier, factory = { mapView }, update = { map ->
        map.overlays.clear()
        if (polyline.size >= 2) {
            map.overlays.add(Polyline().apply {
                setPoints(polyline)
                outlinePaint.color = AColor.parseColor("#FF7A1A")
                outlinePaint.strokeWidth = 14f
            })
        }
        markers.forEach { m ->
            map.overlays.add(Marker(map).apply {
                position = GeoPoint(m.lat, m.lng)
                title = m.title
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            })
        }
        if (showMyLocation) {
            map.overlays.add(myLocation)
        }
        map.controller.animateTo(center, zoom, 400L)
        map.invalidate()
    })
}
