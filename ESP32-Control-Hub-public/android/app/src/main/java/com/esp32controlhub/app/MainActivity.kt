package com.esp32controlhub.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class HubDevice(val id:String,val name:String,val transport:String,val online:Boolean=false)
data class Telemetry(val temperature:Double?,val humidity:Double?,val rssi:Int?,val uptime:Long?,val freeHeap:Long?,val firmware:String?)
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent { MaterialTheme { HubApp() } }}}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun HubApp(){
    val context=LocalContext.current
    val ble=remember{BleManager(context.applicationContext)}
    val sessionStore=remember{SecureSessionStore(context.applicationContext)}
    val cloud=remember{CloudAccountRepository("https://YOUR-WORKER.YOUR-SUBDOMAIN.workers.dev")}
    val appUpdate=remember{AppUpdateInstaller(context.applicationContext)}
    val scanned by ble.devices.collectAsState();val connected by ble.connected.collectAsState();val notification by ble.message.collectAsState()
    val scope=rememberCoroutineScope()
    var session by remember{mutableStateOf<String?>(null)};var offline by remember{mutableStateOf(false)}
    var page by remember{mutableStateOf("Home")};var status by remember{mutableStateOf("Sign in or use local mode")}
    var email by remember{mutableStateOf("")};var password by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)}
    var saved by remember{mutableStateOf(listOf<HubDevice>())};var wifiHost by remember{mutableStateOf("")};var wifiToken by remember{mutableStateOf("")}
    var deviceName by remember{mutableStateOf("")};var deviceId by remember{mutableStateOf("")};var provisionSecret by remember{mutableStateOf<String?>(null)}
    var latest by remember{mutableStateOf<String?>(null)};var updateNotes by remember{mutableStateOf("")};var appRelease by remember{mutableStateOf<AppRelease?>(null)};var updateProgress by remember{mutableIntStateOf(-1)};var firmwareManifest by remember{mutableStateOf<JSONObject?>(null)};var firmwareHistory by remember{mutableStateOf("")};var trackingFirmwareDevice by remember{mutableStateOf<String?>(null)};var monitorText by remember{mutableStateOf("Telemetry not loaded")};var led by remember{mutableStateOf(false)};var relay by remember{mutableStateOf(false)}
    val cloudUrl="https://YOUR-WORKER.YOUR-SUBDOMAIN.workers.dev"
    LaunchedEffect(Unit){session=sessionStore.load()}
    LaunchedEffect(session){val token=session;if(token!=null){try{cloud.me(token);val list=cloud.devices(token).getJSONArray("devices");saved=(0 until list.length()).map{val d=list.getJSONObject(it);HubDevice(d.getString("id"),d.getString("name"),d.getString("transport"),d.optString("last_seen").isNotBlank())}}catch(e:Exception){sessionStore.clear();session=null;status="Session expired. Sign in again."}}}
    LaunchedEffect(trackingFirmwareDevice,session){val id=trackingFirmwareDevice?:return@LaunchedEffect;val token=session?:return@LaunchedEffect;var finished=false;repeat(60){delay(3000);if(trackingFirmwareDevice!=id)return@LaunchedEffect;try{val rows=cloud.updateHistory(token,id).getJSONArray("updates");if(rows.length()>0){val expected=firmwareManifest?.optString("version").orEmpty();val latestRow=(0 until rows.length()).map{rows.getJSONObject(it)}.firstOrNull{it.optString("version")==expected};if(latestRow!=null){val phase=latestRow.optString("status");val detail=latestRow.optString("detail");firmwareHistory="${latestRow.optString("created_at")} • ${latestRow.optString("version")} • $phase $detail";status="Firmware update: $phase $detail";if(phase=="started")updateProgress=0;if(phase=="downloading")updateProgress=Regex("(\\d{1,3})%").find(detail)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0,100)?:updateProgress;if(phase=="validated"){updateProgress=100;finished=true}else if(phase=="failed"){finished=true}}}}catch(_:Exception){};if(finished){trackingFirmwareDevice=null;updateProgress=-1;return@LaunchedEffect}};if(trackingFirmwareDevice==id){status="Firmware progress tracking timed out; refresh update history to check the device.";trackingFirmwareDevice=null;updateProgress=-1}}
    val scanPermissions=if(Build.VERSION.SDK_INT>=31) arrayOf(Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION)
    val permissionRequest=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){result->if(result.values.all{it}){ble.scan();status="Scanning for ESP32 BLE service"}else status="Bluetooth permission denied"}
    fun startScan(){if(scanPermissions.all{ContextCompat.checkSelfPermission(context,it)==PackageManager.PERMISSION_GRANTED}){status=if(ble.scan())"Scanning for 12 seconds" else "Turn Bluetooth on to scan"}else permissionRequest.launch(scanPermissions)}
    fun authenticate(create:Boolean){if(busy)return;busy=true;status=if(create)"Creating account…" else "Signing in…";scope.launch{try{val result=if(create)cloud.register(email.trim(),password)else cloud.login(email.trim(),password);val token=result.getString("accessToken");sessionStore.save(token);session=token;offline=false;password="";status="Signed in as ${result.getJSONObject("user").getString("email")}"}catch(e:Exception){status=e.message?:"Authentication failed"}finally{busy=false}}}
    fun send(command:String,value:Boolean){
        val id=connected?:saved.firstOrNull()?.id?:"demo-esp32"
        val transport:Esp32Transport=when{connected!=null->ble;wifiHost.isNotBlank()->WifiDeviceTransport("http://${wifiHost.trim()}",wifiToken);session!=null&&saved.isNotEmpty()->CloudDeviceTransport(cloudUrl,session!!);else->MockTransport()}
        scope.launch{try{val result=DeviceRepository(transport).send(id,command,value);status=when{result.optBoolean("success")->if(transport is CloudDeviceTransport)"Cloud command queued" else "$command acknowledged";else->"Command failed: ${result.optString("error","ESP32 rejected command")}"}}catch(e:Exception){status="Command failed: ${e.message}"}}
    }
    Scaffold(topBar={TopAppBar(title={Text("ESP32 Control Hub")})},bottomBar={if(session!=null||offline)NavigationBar{listOf("Home","Devices","Control","Monitor","Firmware","Settings","About").forEach{item->NavigationBarItem(selected=page==item,onClick={page=item},icon={},label={Text(item)})}}}){pad->Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)){
        if(session==null&&!offline){
            Text("Sign in",style=MaterialTheme.typography.headlineMedium);Text("Create an account or sign in to manage cloud-registered devices.")
            OutlinedTextField(email,{email=it},label={Text("Email")},singleLine=true,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(password,{password=it},label={Text("Password (12+ characters)")},singleLine=true,modifier=Modifier.fillMaxWidth())
            Button(enabled=!busy&&email.isNotBlank()&&password.length>=12,onClick={authenticate(false)}){Text(if(busy)"Please wait" else "Login")}
            TextButton(enabled=!busy&&email.isNotBlank()&&password.length>=12,onClick={authenticate(true)}){Text("Create account")}
            OutlinedButton(onClick={offline=true;status="Local mode ready; cloud sign-in is off"}){Text("Continue in local mode")}
            Text(status,style=MaterialTheme.typography.bodySmall)
        }else when(page){
            "Home"->{Text("Device hub",style=MaterialTheme.typography.headlineMedium);Text("${saved.size} cloud-registered • ${scanned.size} BLE discovered");Text("BLE ${if(connected==null)"disconnected" else "connected"} • Cloud ${if(session==null)"offline" else "signed in"} • Wi-Fi ${if(wifiHost.isBlank())"not configured" else "configured"}");Text(status)}
            "Devices"->{Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text("Devices",Modifier.weight(1f),style=MaterialTheme.typography.headlineMedium);Button(onClick={startScan()}){Text("Scan BLE")}};if(saved.isEmpty()&&scanned.isEmpty())Text("No saved devices. Register a device or scan nearby.");LazyColumn(Modifier.weight(1f)){items(saved){d->Card(Modifier.fillMaxWidth().padding(vertical=4.dp)){Column(Modifier.padding(12.dp)){Text(d.name,style=MaterialTheme.typography.titleMedium);Text("${d.transport} • ${d.id} • ${if(d.online)"Online" else "Offline"}")}}};items(scanned){d->Card(Modifier.fillMaxWidth().padding(vertical=4.dp)){Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){Column(Modifier.weight(1f)){Text(d.name);Text("BLE • ${d.id}")};if(connected==d.id)TextButton(onClick={ble.disconnect();status="Disconnected"}){Text("Disconnect")}else TextButton(onClick={ble.connect(d.id){ok,msg->status=msg}}){Text("Connect")}}}}};if(session!=null){OutlinedTextField(deviceName,{deviceName=it},label={Text("Device name")},singleLine=true);OutlinedTextField(deviceId,{deviceId=it},label={Text("Device ID (unique)")},singleLine=true);Button(enabled=deviceName.isNotBlank()&&deviceId.isNotBlank(),onClick={scope.launch{try{val d=cloud.addDevice(session!!,deviceId.trim(),deviceName.trim(),"wifi");provisionSecret=d.getString("deviceSecret");saved=saved+HubDevice(deviceId.trim(),deviceName.trim(),"wifi");status="Device registered. Save its secret now."}catch(e:Exception){status="Register failed: ${e.message}"}}}){Text("Register cloud device")}};provisionSecret?.let{AlertDialog(onDismissRequest={provisionSecret=null},title={Text("Provision this device")},text={Text("Copy this one-time device secret into ignored firmware secrets.h. It cannot be retrieved again.")},confirmButton={TextButton(onClick={val clip=android.content.ClipData.newPlainText("ESP32 device secret",it);context.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(clip);provisionSecret=null;status="Device secret copied"}){Text("Copy and close")}},dismissButton={TextButton(onClick={provisionSecret=null}){Text("Close")}})}}
            "Control"->{Text("Device control",style=MaterialTheme.typography.headlineMedium);Text("BLE ${connected?:"not connected"} • Wi-Fi ${wifiHost.ifBlank{"not set"}}");Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("LED");Switch(checked=led,onCheckedChange={led=it;send("led",it)})};Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("Relay");Switch(checked=relay,onCheckedChange={relay=it;send("relay",it)})};notification?.let{Text("ESP32 response: $it")}}
            "Monitor"->{Text("Monitor",style=MaterialTheme.typography.headlineMedium);Button(onClick={scope.launch{try{monitorText=when{connected!=null->notification?:"Waiting for BLE telemetry notification";wifiHost.isNotBlank()->WifiDeviceTransport("http://${wifiHost.trim()}",wifiToken).telemetry(connected?:saved.firstOrNull()?.id?:"local").toString(2);session!=null&&saved.isNotEmpty()->CloudDeviceTransport(cloudUrl,session!!).status(saved.first().id).toString(2);else->MockTransport().status("mock").toString(2)};status="Telemetry refreshed"}catch(e:Exception){monitorText="Telemetry unavailable: ${e.message}";status="Monitor request failed"}}}){Text("Refresh telemetry")};Text(monitorText)}
            "Firmware"->{
                Text("Firmware update",style=MaterialTheme.typography.headlineMedium)
                Text("Board: esp32dev • Update requires Wi-Fi and a provisioned HTTPS CA on the ESP32.")
                Button(onClick={scope.launch{try{val response=cloud.latestFirmware("esp32dev");firmwareManifest=response.optJSONObject("firmware");status=if(firmwareManifest==null)"No firmware release is published for this board" else "Firmware ${firmwareManifest!!.optString("version")} is available"}catch(e:Exception){status="Firmware check failed: ${e.message}"}}}){Text("Check firmware release")}
                firmwareManifest?.let{manifest->
                    Text("Version ${manifest.optString("version")} • ${manifest.optLong("size")} bytes\nSHA-256 ${manifest.optString("sha256")}\n${manifest.optString("release_notes")}")
                    Button(enabled=updateProgress<0,onClick={scope.launch{val target=saved.firstOrNull()?.id;try{updateProgress=0;if(session!=null&&target!=null)trackingFirmwareDevice=target;if(wifiHost.isNotBlank()){WifiDeviceTransport("http://${wifiHost.trim()}",wifiToken).firmwareUpdate(manifest);status="ESP32 accepted the verified image and is rebooting."}else if(session!=null&&target!=null){val command=JSONObject().put("command","firmware_update").put("commandId",UUID.randomUUID().toString()).put("manifest",manifest);val result=CloudDeviceTransport(cloudUrl,session!!).command(target,command);status="Cloud update ${result.optString("status","queued")}; waiting for device progress."}else status="Configure Wi-Fi or sign in and register a cloud device first."}catch(e:Exception){status="Firmware update failed: ${e.message}"}finally{if(trackingFirmwareDevice==null)updateProgress=-1}}}){Text(if(updateProgress<0)if(wifiHost.isNotBlank())"Update over Wi-Fi" else "Queue cloud update" else "Firmware download $updateProgress%")}
                    if(updateProgress>=0)LinearProgressIndicator(progress={updateProgress/100f},modifier=Modifier.fillMaxWidth())
                }
                if(session!=null&&saved.isNotEmpty()){Button(onClick={scope.launch{try{val updates=cloud.updateHistory(session!!,saved.first().id).getJSONArray("updates");firmwareHistory=if(updates.length()==0)"No update history" else (0 until updates.length()).joinToString("\n"){val row=updates.getJSONObject(it);"${row.optString("created_at")} • ${row.optString("version")} • ${row.optString("status")} ${row.optString("detail")}"}}catch(e:Exception){firmwareHistory="Update history unavailable: ${e.message}"}}}){Text("Refresh update history")};Text(firmwareHistory)}
            }
            "Settings"->{Text("Settings",style=MaterialTheme.typography.headlineMedium);OutlinedTextField(wifiHost,{wifiHost=it},label={Text("ESP32 LAN IP (e.g. 192.168.1.42)")},singleLine=true,modifier=Modifier.fillMaxWidth());OutlinedTextField(wifiToken,{wifiToken=it},label={Text("Device token for local HTTP")},singleLine=true,modifier=Modifier.fillMaxWidth());Button(onClick={scope.launch{try{val h=WifiDeviceTransport("http://${wifiHost.trim()}",wifiToken).health();status=if(h.optBoolean("ok"))"ESP32 LAN health passed" else "Unexpected health response"}catch(e:Exception){status="Local Wi-Fi check failed: ${e.message}"}}}){Text("Check local ESP32")};Button(onClick={scope.launch{try{val v=cloud.latestApp();latest=v.optString("latestVersion");updateNotes=v.optString("releaseNotes");val url=v.optString("downloadUrl");val hash=v.optString("sha256");appRelease=if(url.isNotBlank()&&hash.isNotBlank())AppRelease(latest!!,url,hash,updateNotes)else null;status=if(appRelease==null)"Latest version: $latest (APK release is not configured)" else "Latest Android version: $latest"}catch(e:Exception){status="Version check failed: ${e.message}"}}}){Text("Check app update")};latest?.let{Text("Current ${BuildConfig.VERSION_NAME} • Latest $it\n$updateNotes")};appRelease?.let{release->Button(enabled=updateProgress<0,onClick={scope.launch{try{updateProgress=0;val opened=appUpdate.downloadAndPrompt(release){updateProgress=it};status=if(opened)"Verified APK opened in Android installer; approve installation there." else "APK verified. Allow installs from ESP32 Control Hub on the settings page, then tap download again."}catch(e:Exception){status="App update failed: ${e.message}"}finally{updateProgress=-1}}}){Text(if(updateProgress<0)"Download and install APK" else "Downloading $updateProgress%")};if(updateProgress>=0)LinearProgressIndicator(progress={updateProgress/100f},modifier=Modifier.fillMaxWidth())};if(session!=null)TextButton(onClick={sessionStore.clear();session=null;offline=false;page="Home";status="Signed out"}){Text("Logout")}}
            else->{Text("About",style=MaterialTheme.typography.headlineMedium);Text("ESP32 Control Hub 1.0.0");Text("BLE and direct LAN can work without Cloudflare.")}
        }
    }}
}
