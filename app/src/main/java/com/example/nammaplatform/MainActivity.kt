package com.example.nammaplatform

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.nammaplatform.ui.theme.NAMMAPLATFORMTheme
import com.google.android.gms.location.*
import org.json.JSONArray
import java.util.*

// Data Models
data class Station(val name: String, val nameKn: String)
data class Train(val id: String, val name: String, val nameKn: String, val time: String, val platform: String, val coaches: List<String>, val station: String)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        
        enableEdgeToEdge()
        setContent {
            NAMMAPLATFORMTheme {
                NammaPlatformApp(
                    onSpeak = { text -> speak(text) },
                    fusedLocationClient = fusedLocationClient
                )
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setLanguage(Locale("kn", "IN"))
        }
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NammaPlatformApp(onSpeak: (String) -> Unit, fusedLocationClient: FusedLocationProviderClient) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("ನಿಲ್ದಾಣ (Station)", "ನನ್ನ ಪ್ರಯಾಣ (My Journey)")

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("ನಮ್ಮ ಪ್ಲಾಟ್‌ಫಾರ್ಮ್", fontWeight = FontWeight.Bold, fontSize = 26.sp) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> StationInfoScreen(onSpeak)
                1 -> MyJourneyScreen(fusedLocationClient)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationInfoScreen(onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val stations = listOf(Station("Tumakuru", "ತುಮಕೂರು"), Station("Arasikere", "ಅರಸೀಕೆರೆ"), Station("Tiptur", "ತಿಪಟೂರು"), Station("Gubbi", "ಗುಬ್ಬಿ"))
    
    val allTrains = remember { mutableStateListOf<Train>() }
    LaunchedEffect(Unit) {
        val jsonString = context.assets.open("train_data.json").bufferedReader().use { it.readText() }
        val jsonArray = JSONArray(jsonString)
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            val coachesArray = obj.getJSONArray("coaches")
            val coaches = List(coachesArray.length()) { j -> coachesArray.getString(j) }
            allTrains.add(Train(obj.getString("id"), obj.getString("name"), obj.getString("nameKn"), obj.getString("time"), obj.getString("platform"), coaches, obj.getString("station")))
        }
    }

    var selectedStation by remember { mutableStateOf(stations[0]) }
    var expanded by remember { mutableStateOf(false) }
    val filteredTrains = allTrains.filter { it.station == selectedStation.name }.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Color(0xFFF0F2F5)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("ನಿಮ್ಮ ನಿಲ್ದಾಣವನ್ನು ಆರಿಸಿ (Select Station):", fontWeight = FontWeight.Bold)
            Box {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { expanded = true },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(selectedStation.nameKn + " (" + selectedStation.name + ")", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    stations.forEach { station ->
                        DropdownMenuItem(text = { Text(station.nameKn + " (" + station.name + ")") }, onClick = { selectedStation = station; expanded = false })
                    }
                }
            }
        }
        items(filteredTrains) { train -> TrainInfoCard(train, onSpeak) }
    }
}

@Composable
fun MyJourneyScreen(fusedLocationClient: FusedLocationProviderClient) {
    val context = LocalContext.current
    var speed by remember { mutableFloatStateOf(0f) }
    var locationName by remember { mutableStateOf("ಲೋಡ್ ಆಗುತ್ತಿದೆ... (Loading...)") }
    var isManuallyOnTrain by remember { mutableStateOf(false) }
    var isAutoOnTrain by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }
    
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ -> }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000).build()
        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    speed = (location.speed * 3.6f) // m/s to km/h
                    isAutoOnTrain = speed > 5.0f
                    
                    // Reverse Geocoding to get place name
                    try {
                        val geocoder = android.location.Geocoder(context, Locale.getDefault())
                        val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                        if (!addresses.isNullOrEmpty()) {
                            val address = addresses[0]
                            val subLocality = address.subLocality ?: ""
                            val locality = address.locality ?: ""
                            locationName = if (subLocality.isNotEmpty()) "$subLocality, $locality" else locality
                            if (locationName.isEmpty()) locationName = "ತಿಳಿಯದ ಸ್ಥಳ (Unknown Place)"
                        } else {
                            locationName = "ಸ್ಥಳ ಸಿಗುತ್ತಿಲ್ಲ (Location not found)"
                        }
                    } catch (e: Exception) {
                        locationName = "Lat: ${String.format("%.2f", location.latitude)}, Lon: ${String.format("%.2f", location.longitude)}"
                    }
                }
            }
        }
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
    }

    val isOnTrain = isAutoOnTrain || isManuallyOnTrain

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Speedometer
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(200.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).border(4.dp, MaterialTheme.colorScheme.secondary, CircleShape)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(String.format("%.0f", speed), fontSize = 64.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("ಕಿ.ಮೀ/ಗಂ (km/h)", fontSize = 16.sp, color = Color.White)
            }
        }

        // Manual Selection Toggle
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color.LightGray)
        ) {
            Row(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("ನೀವು ರೈಲಿನಲ್ಲಿದ್ದೀರಾ? (Are you in the train?)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(if (isManuallyOnTrain) "ಹೌದು (Yes)" else "ಇಲ್ಲ (No)", color = Color.Gray)
                }
                Switch(
                    checked = isManuallyOnTrain,
                    onCheckedChange = { isManuallyOnTrain = it }
                )
            }
        }

        // On-Train Status
        Card(
            colors = CardDefaults.cardColors(containerColor = if (isOnTrain) Color(0xFF4CAF50) else Color(0xFFF44336)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (isOnTrain) Icons.Default.DirectionsTransit else Icons.Default.PersonPinCircle, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    if (isOnTrain) "ನೀವು ಈಗ ರೈಲಿನಲ್ಲಿದ್ದೀರಿ (You are on the train)" else "ನೀವು ರೈಲಿನಲ್ಲಿಲ್ಲ (Not on train)",
                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp
                )
            }
        }

        // Current Tracking
        Card(modifier = Modifier.fillMaxWidth(), border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("ಪ್ರಸ್ತುತ ಸ್ಥಳ (Current Location):", fontWeight = FontWeight.Bold)
                Text(locationName, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Feedback Section
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, Color.LightGray)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ಅಭಿಪ್ರಾಯ ತಿಳಿಸಿ (Feedback):", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = feedbackText,
                    onValueChange = { feedbackText = it },
                    placeholder = { Text("ನಿಮ್ಮ ಅನುಭವವನ್ನು ಇಲ್ಲಿ ಬರೆಯಿರಿ... (Write here)") },
                    modifier = Modifier.fillMaxWidth().height(100.dp)
                )
                Button(onClick = { feedbackText = "" }, modifier = Modifier.align(Alignment.End)) {
                    Text("ಕಳುಹಿಸಿ (Submit)")
                }
            }
        }
    }
}

@Composable
fun TrainInfoCard(train: Train, onSpeak: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(train.nameKn, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("${train.id} - ${train.name}", fontSize = 14.sp)
                    Text("ಸಮಯ: ${train.time}", color = Color(0xFF003399), fontWeight = FontWeight.Bold)
                }
                Surface(color = MaterialTheme.colorScheme.secondary, shape = RoundedCornerShape(12.dp), border = BorderStroke(2.dp, Color.Black)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
                        Text("ಪ್ಲಾಟ್‌ಫಾರ್ಮ್", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(train.platform, fontSize = 32.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("ಬೋಗಿಗಳ ಜೋಡಣೆ (Coach Layout):", fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                train.coaches.forEach { CoachView(it) }
            }
            Button(onClick = { onSpeak("ರೈಲು ${train.nameKn} ಪ್ಲಾಟ್‌ಫಾರ್ಮ್ ${train.platform} ಕ್ಕೆ ಬರಲಿದೆ.") }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ಕೇಳಿ (Speak)")
            }
        }
    }
}

@Composable
fun CoachView(name: String) {
    val bgColor = when {
        name == "ENG" -> Color.Black
        name.contains("GEN") -> Color(0xFFFF9800)
        name.contains("LADIES") -> Color(0xFFE91E63)
        else -> Color(0xFF003399)
    }
    Box(modifier = Modifier.background(bgColor, RoundedCornerShape(4.dp)).border(2.dp, Color.Black, RoundedCornerShape(4.dp)).width(70.dp).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}
