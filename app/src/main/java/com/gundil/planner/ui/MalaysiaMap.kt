package com.gundil.planner.ui

import android.annotation.SuppressLint
import android.view.MotionEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.gundil.planner.core.model.MalaysiaPlaces
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

data class MapPin(val title: String, val subtitle: String, val latitude: Double, val longitude: Double)

/**
 * OpenStreetMap view limited to Malaysia. Shows pins, and an optional route line between them.
 * Long-press on the map calls [onLongPress] (used to add a place).
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun MalaysiaMap(
    pins: List<MapPin>,
    modifier: Modifier = Modifier,
    showRoute: Boolean = false,
    hint: String? = null,
    onLongPress: ((Double, Double) -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val longPress = rememberUpdatedState(onLongPress)
    val routeColor = MaterialTheme.colorScheme.primary.toArgb()

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT)
            minZoomLevel = 5.0
            maxZoomLevel = 19.0
            setScrollableAreaLimitDouble(
                BoundingBox(MalaysiaPlaces.NORTH + 1, MalaysiaPlaces.EAST + 1, MalaysiaPlaces.SOUTH - 1, MalaysiaPlaces.WEST - 1)
            )
            controller.setZoom(5.5)
            controller.setCenter(GeoPoint(MalaysiaPlaces.CENTER_LAT, MalaysiaPlaces.CENTER_LON))
            // Let the map take drags inside scrolling screens.
            setOnTouchListener { v, event ->
                if (event.action == MotionEvent.ACTION_DOWN) v.parent?.requestDisallowInterceptTouchEvent(true)
                false
            }
        }
    }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    Box(modifier.clip(MaterialTheme.shapes.medium)) {
        AndroidView(
            factory = { mapView },
            update = { map ->
                map.overlays.clear()
                map.overlays.add(MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?) = false
                    override fun longPressHelper(p: GeoPoint?): Boolean {
                        val cb = longPress.value ?: return false
                        p?.let { cb(it.latitude, it.longitude) }
                        return true
                    }
                }))
                val points = pins.map { GeoPoint(it.latitude, it.longitude) }
                if (showRoute && points.size > 1) {
                    map.overlays.add(Polyline(map).apply {
                        setPoints(points)
                        outlinePaint.color = routeColor
                        outlinePaint.strokeWidth = 8f
                    })
                }
                pins.forEachIndexed { i, pin ->
                    map.overlays.add(Marker(map).apply {
                        position = points[i]
                        title = if (showRoute && pins.size > 1) "${i + 1}. ${pin.title}" else pin.title
                        snippet = pin.subtitle
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    })
                }
                when (points.size) {
                    0 -> Unit
                    1 -> {
                        map.controller.setZoom(12.0)
                        map.controller.setCenter(points[0])
                    }
                    else -> map.post {
                        runCatching { map.zoomToBoundingBox(BoundingBox.fromGeoPoints(points).increaseByScale(1.4f), false, 48) }
                    }
                }
                map.invalidate()
            },
        )
        Surface(
            Modifier.align(Alignment.BottomEnd).padding(4.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
            shape = MaterialTheme.shapes.extraSmall,
        ) {
            Text("© OpenStreetMap contributors", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.labelSmall)
        }
        if (hint != null) {
            Surface(
                Modifier.align(Alignment.TopCenter).padding(6.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(hint, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
