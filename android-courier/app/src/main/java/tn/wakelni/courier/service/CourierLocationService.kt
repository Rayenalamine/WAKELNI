package tn.wakelni.courier.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.wakelni.courier.R
import tn.wakelni.courier.data.repository.CourierDeliveryRepository

data class TrackingServiceState(
    val isSharing: Boolean = false,
    val activeOrderId: String? = null,
    val lastLat: Double? = null,
    val lastLng: Double? = null,
    val lastUpdateMs: Long? = null,
    val gpsDisabled: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * Foreground location service that streams real GPS coordinates to orderTracking/{orderId}
 * only during an active assigned delivery. Stops automatically when the delivery ends or
 * if Firestore authorization fails.
 */
class CourierLocationService : Service(), LocationListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: CourierDeliveryRepository
    private var locationManager: LocationManager? = null
    private var currentOrderId: String? = null
    private var lastWriteAtMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        repository = CourierDeliveryRepository(applicationContext)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTracking()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val orderId = intent.getStringExtra(EXTRA_ORDER_ID)
                if (orderId.isNullOrBlank()) {
                    stopTracking()
                    return START_NOT_STICKY
                }
                startForeground(NOTIFICATION_ID, buildNotification(orderId))
                startLocationUpdates(orderId)
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        removeLocationUpdates()
        serviceScope.cancel()
        _state.value = TrackingServiceState()
        super.onDestroy()
    }

    override fun onLocationChanged(location: Location) {
        val orderId = currentOrderId ?: return
        if (isMockLocation(location)) {
            _state.value = _state.value.copy(
                errorMessage = getString(R.string.error_mock_location_rejected),
            )
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastWriteAtMs < MIN_WRITE_INTERVAL_MS) return
        lastWriteAtMs = now

        val lat = location.latitude
        val lng = location.longitude
        serviceScope.launch {
            val res = repository.updateOrderTracking(orderId, lat, lng)
            res.fold(
                onSuccess = {
                    _state.value = _state.value.copy(
                        isSharing = true,
                        activeOrderId = orderId,
                        lastLat = lat,
                        lastLng = lng,
                        lastUpdateMs = System.currentTimeMillis(),
                        gpsDisabled = false,
                        errorMessage = null,
                    )
                },
                onFailure = { err ->
                    _state.value = _state.value.copy(
                        errorMessage = err.localizedMessage
                            ?: getString(R.string.error_tracking_upload),
                    )
                },
            )
        }
    }

    override fun onProviderDisabled(provider: String) {
        _state.value = _state.value.copy(gpsDisabled = true)
    }

    override fun onProviderEnabled(provider: String) {
        _state.value = _state.value.copy(gpsDisabled = false)
    }

    private fun startLocationUpdates(orderId: String) {
        if (!hasLocationPermission(applicationContext)) {
            _state.value = TrackingServiceState(
                isSharing = false,
                errorMessage = getString(R.string.location_permission_denied),
            )
            stopSelf()
            return
        }

        val lm = locationManager
        if (lm == null || !isAnyLocationProviderEnabled(lm)) {
            _state.value = TrackingServiceState(
                isSharing = false,
                activeOrderId = orderId,
                gpsDisabled = true,
            )
            stopSelf()
            return
        }

        currentOrderId = orderId
        removeLocationUpdates()

        try {
            val provider = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    lm.isProviderEnabled(LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                else -> LocationManager.NETWORK_PROVIDER
            }
            lm.requestLocationUpdates(
                provider,
                MIN_TIME_MS,
                MIN_DISTANCE_M,
                this,
                Looper.getMainLooper(),
            )
            _state.value = TrackingServiceState(
                isSharing = true,
                activeOrderId = orderId,
                gpsDisabled = false,
                errorMessage = null,
            )
        } catch (sec: SecurityException) {
            _state.value = TrackingServiceState(
                isSharing = false,
                errorMessage = sec.localizedMessage,
            )
            stopSelf()
        }
    }

    private fun removeLocationUpdates() {
        runCatching { locationManager?.removeUpdates(this) }
    }

    private fun stopTracking() {
        removeLocationUpdates()
        currentOrderId = null
        _state.value = TrackingServiceState()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.tracking_notif_channel),
                NotificationManager.IMPORTANCE_LOW,
            )
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(orderId: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.tracking_notif_body, orderId.take(8)))
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "wakelni_courier_tracking"
        private const val NOTIFICATION_ID = 4102
        private const val ACTION_START = "tn.wakelni.courier.action.START_TRACKING"
        private const val ACTION_STOP = "tn.wakelni.courier.action.STOP_TRACKING"
        private const val EXTRA_ORDER_ID = "extra_order_id"
        private const val MIN_TIME_MS = 5_000L
        private const val MIN_DISTANCE_M = 15f
        private const val MIN_WRITE_INTERVAL_MS = 4_000L

        private val _state = MutableStateFlow(TrackingServiceState())
        val state: StateFlow<TrackingServiceState> = _state.asStateFlow()

        fun hasLocationPermission(context: Context): Boolean {
            val fine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            return fine || coarse
        }

        fun isAnyLocationProviderEnabled(lm: LocationManager): Boolean {
            return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }

        @Suppress("DEPRECATION")
        fun isMockLocation(location: Location): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                location.isMock
            } else {
                location.isFromMockProvider
            }
        }

        fun start(context: Context, orderId: String) {
            val intent = Intent(context, CourierLocationService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_ORDER_ID, orderId)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, CourierLocationService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}

