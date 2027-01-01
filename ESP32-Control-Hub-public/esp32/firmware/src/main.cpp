#include <Arduino.h>
#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <HTTPClient.h>
#include <Update.h>
#include <esp_ota_ops.h>
#include <mbedtls/sha256.h>
#include <WebServer.h>
#include <ArduinoJson.h>
#include "firmware_version.h"
// NimBLE leaves enough RAM for HTTPS; writes require pairing with a 6-digit PIN
#ifndef ENABLE_BLE
#define ENABLE_BLE 1
#endif
#if ENABLE_BLE
#include <NimBLEDevice.h>
#endif
#if __has_include("secrets.h")
#include "secrets.h"
#endif
#ifndef WIFI_SSID
#define WIFI_SSID ""
#define WIFI_PASSWORD ""
#endif
#ifndef DEVICE_ID
#define DEVICE_ID "esp32-unprovisioned"
#endif
#ifndef DEVICE_TOKEN
#define DEVICE_TOKEN ""
#endif
#ifndef SERVER_URL
#define SERVER_URL ""
#endif
#ifndef CLOUD_ROOT_CA
#include "ca_certs.h"
#endif
static const char *FW_VERSION=HUB_FW_VERSION;
static const char *BOARD_ID="esp32dev";
static const char *SERVICE_UUID="7b4e0001-9c1a-4e83-a801-312a1770aa01";
static const char *RX_UUID="7b4e0002-9c1a-4e83-a801-312a1770aa01";
static const char *TX_UUID="7b4e0003-9c1a-4e83-a801-312a1770aa01";
constexpr uint8_t LED_PIN=2, RELAY_PIN=4;
WebServer server(80);
#if ENABLE_BLE
NimBLECharacteristic *tx=nullptr;String bleRaw;volatile bool bleReady=false;
#endif

bool ledState=false, relayState=false, serverStarted=false; unsigned long lastCloudPoll=0,lastTelemetry=0,nextWifiTry=0; uint32_t wifiBackoff=10000,cloudBackoff=2000;
volatile int otaProgress=0; String otaState="idle";
bool otaValidatedPending=false;
int pwmPins[8]={-1,-1,-1,-1,-1,-1,-1,-1};
int pwmChannel(int pin){for(int i=0;i<8;i++)if(pwmPins[i]==pin)return i;for(int i=0;i<8;i++)if(pwmPins[i]<0){pwmPins[i]=pin;return i;}return -1;}
// 0=free 1=output 2=input 3=pwm 4=servo
uint8_t pinUse[40]={0},pinValue[40]={0};bool telemetryDue=true;
String commandIds[16];uint8_t commandCursor=0;int servoPin=-1;
bool seenCommand(String id){if(!id.length())return false;for(auto &saved:commandIds)if(saved==id)return true;return false;}
void rememberCommand(String id){if(id.length())commandIds[commandCursor++%16]=id;}
String responseJson(JsonDocument &doc){String out;serializeJson(doc,out);return out;}
bool otaInstall(JsonObjectConst manifest);
void sendJson(int code,JsonDocument &doc){server.send(code,"application/json",responseJson(doc));}
bool allowedPin(int pin){const int safe[]={2,4,13,14,16,17,18,19,21,22,23,25,26,27,32,33};for(int p:safe)if(p==pin)return true;return false;}
int compareVersion(const String&a,const String&b){unsigned int av[3]={0},bv[3]={0};if(sscanf(a.c_str(),"%u.%u.%u",&av[0],&av[1],&av[2])!=3||sscanf(b.c_str(),"%u.%u.%u",&bv[0],&bv[1],&bv[2])!=3)return -2;for(int i=0;i<3;i++){if(av[i]<bv[i])return -1;if(av[i]>bv[i])return 1;}return 0;}
bool executeCommand(JsonDocument &in,JsonDocument &out){String command=in["command"]|"";String id=in["commandId"]|"";out["commandId"]=id;out["command"]=command;if(id.length()&&seenCommand(id)){out["success"]=true;out["duplicate"]=true;return true;}
 if(command=="firmware_update"){JsonVariant manifest=in["manifest"];if(!manifest.is<JsonObject>()){out["success"]=false;out["error"]="invalid_manifest";return false;}bool ok=otaInstall(manifest.as<JsonObjectConst>());out["success"]=ok;if(!ok)out["error"]=otaState;else out["version"]=manifest["version"];return ok;}
 if(command=="led"||command=="relay"){if(!in["value"].is<bool>()){out["success"]=false;out["error"]="boolean_value_required";return false;}bool value=in["value"].as<bool>();uint8_t pin=command=="led"?LED_PIN:RELAY_PIN;digitalWrite(pin,value?HIGH:LOW);if(command=="led")ledState=value;else relayState=value;telemetryDue=true;out["success"]=true;out["value"]=value;rememberCommand(id);return true;}
 if(command=="gpio"){int pin=in["pin"]|-1;String mode=in["mode"]|"";if(!allowedPin(pin)||(mode!="input"&&mode!="output")){out["success"]=false;out["error"]="gpio_not_allowed";return false;}if(mode=="input"){pinMode(pin,INPUT);pinUse[pin]=2;telemetryDue=true;out["value"]=digitalRead(pin);}else{if(!in["value"].is<bool>()&& !in["value"].is<int>()){out["success"]=false;out["error"]="invalid_gpio_value";return false;}int value=in["value"].as<int>();if(value!=0&&value!=1){out["success"]=false;out["error"]="invalid_gpio_value";return false;}pinMode(pin,OUTPUT);digitalWrite(pin,value);pinUse[pin]=1;pinValue[pin]=value;telemetryDue=true;if(pin==LED_PIN)ledState=value;else if(pin==RELAY_PIN)relayState=value;out["value"]=value;}out["pin"]=pin;out["success"]=true;rememberCommand(id);return true;}
 if(command=="pwm"){int pin=in["pin"]|-1,frequency=in["frequency"]|0,duty=in["duty"]|-1;if(!allowedPin(pin)||frequency<1||frequency>40000||duty<0||duty>255){out["success"]=false;out["error"]="invalid_pwm";return false;}if(pin==LED_PIN||pin==RELAY_PIN){out["success"]=false;out["error"]="reserved_pin";return false;}int channel=pwmChannel(pin);if(channel<0){out["success"]=false;out["error"]="no_free_pwm_channel";return false;}ledcSetup(channel,frequency,8);ledcAttachPin(pin,channel);ledcWrite(channel,duty);pinUse[pin]=3;pinValue[pin]=duty;telemetryDue=true;out["success"]=true;out["pin"]=pin;out["frequency"]=frequency;out["duty"]=duty;rememberCommand(id);return true;}
 if(command=="servo"){int pin=in["pin"]|-1,angle=in["angle"]|-1;if(!allowedPin(pin)||pin==LED_PIN||pin==RELAY_PIN||angle<0||angle>180){out["success"]=false;out["error"]="invalid_servo";return false;}if(servoPin!=pin){if(servoPin>=0){ledcDetachPin(servoPin);pinUse[servoPin]=0;}servoPin=pin;}constexpr int servoChannel=15;ledcSetup(servoChannel,50,16);ledcAttachPin(pin,servoChannel);uint32_t pulseMicros=500U+(static_cast<uint32_t>(angle)*2000U)/180U;uint32_t duty=(pulseMicros*65535U)/20000U;ledcWrite(servoChannel,duty);pinUse[pin]=4;pinValue[pin]=angle;telemetryDue=true;out["success"]=true;out["pin"]=pin;out["angle"]=angle;out["pulseMicros"]=pulseMicros;rememberCommand(id);return true;}
 out["success"]=false;out["error"]="unsupported_command";return false;
}
uint32_t blePin(){uint32_t h=2166136261u;for(const char*p=DEVICE_TOKEN;*p;p++)h=(h^(uint8_t)*p)*16777619u;return h%900000u+100000u;}
void telemetry(JsonDocument &d){d["deviceId"]=DEVICE_ID;d["firmware"]=FW_VERSION;d["board"]=BOARD_ID;d["uptime"]=millis()/1000;d["rssi"]=WiFi.isConnected()?WiFi.RSSI():0;d["freeHeap"]=ESP.getFreeHeap();d["led"]=ledState;d["relay"]=relayState;d["otaProgress"]=otaProgress;d["otaState"]=otaState;d["ssid"]=WiFi.SSID();d["ip"]=WiFi.localIP().toString();d["mac"]=WiFi.macAddress();
 for(int p=0;p<40;p++)if(pinUse[p]){JsonObject o=d["pins"][String(p)].to<JsonObject>();o["m"]=pinUse[p];o["v"]=pinUse[p]==2?digitalRead(p):pinValue[p];}}
bool authorizedLocal(){String supplied=server.header("X-Device-Token");return strlen(DEVICE_TOKEN)>0&&supplied==DEVICE_TOKEN;}
void handleHealth(){JsonDocument d;d["ok"]=true;d["deviceId"]=DEVICE_ID;d["firmware"]=FW_VERSION;sendJson(200,d);}
void handleStatus(){if(!authorizedLocal()){server.send(401,"application/json","{\"error\":\"unauthorized\"}");return;}JsonDocument d;d["online"]=true;telemetry(d);sendJson(200,d);}
void handleTelemetry(){if(!authorizedLocal()){server.send(401,"application/json","{\"error\":\"unauthorized\"}");return;}JsonDocument d;telemetry(d);sendJson(200,d);}
void handleCommand(){if(!authorizedLocal()){server.send(401,"application/json","{\"error\":\"unauthorized\"}");return;}JsonDocument in,out;auto err=deserializeJson(in,server.arg("plain"));if(err){server.send(400,"application/json","{\"error\":\"invalid_json\"}");return;}bool ok=executeCommand(in,out);sendJson(ok?200:400,out);}
void handleOta(){if(!authorizedLocal()){server.send(401,"application/json","{\"error\":\"unauthorized\"}");return;}JsonDocument in,out;if(deserializeJson(in,server.arg("plain"))||!in["manifest"].is<JsonObject>()){server.send(400,"application/json","{\"error\":\"invalid_manifest\"}");return;}String version=in["manifest"]["version"]|"";bool ok=otaInstall(in["manifest"].as<JsonObjectConst>());out["success"]=ok;out["version"]=version;out["state"]=otaState;out["progress"]=otaProgress;sendJson(ok?202:400,out);}
void handleOtaStatus(){JsonDocument d;d["state"]=otaState;d["progress"]=otaProgress;d["firmware"]=FW_VERSION;sendJson(200,d);}
void localRoutes(){const char*headers[]={"X-Device-Token"};server.collectHeaders(headers,1);server.on("/health",HTTP_GET,handleHealth);server.on("/status",HTTP_GET,handleStatus);server.on("/telemetry",HTTP_GET,handleTelemetry);server.on("/command",HTTP_POST,handleCommand);server.on("/ota",HTTP_POST,handleOta);server.on("/ota/status",HTTP_GET,handleOtaStatus);server.on("/api/device/status",HTTP_GET,handleStatus);server.on("/api/device/command",HTTP_POST,handleCommand);server.begin();serverStarted=true;Serial.println("[WIFI] Local HTTP server ready");}
bool cloudRequest(const String&path,const String&method,const String&payload,String&response){if(!strlen(SERVER_URL)||!strlen(DEVICE_TOKEN)||!strlen(CLOUD_ROOT_CA))return false;static WiFiClientSecure tls;static HTTPClient http;static bool ready=false;if(!ready){tls.setCACert(CLOUD_ROOT_CA);http.setReuse(true);ready=true;}String url=String(SERVER_URL)+path;if(!http.begin(tls,url))return false;http.setTimeout(4000);http.addHeader("X-Device-ID",DEVICE_ID);http.addHeader("X-Device-Token",DEVICE_TOKEN);if(method=="POST")http.addHeader("Content-Type","application/json");int code=method=="GET"?http.GET():http.POST(payload);if(code>0)response=http.getString();http.end();if(code<0)tls.stop();if(code>0&&code<300){static bool first=true;if(first){first=false;Serial.println("[CLOUD] connected to the website");}}if(code<200||code>=300)Serial.printf("[CLOUD] %s failed, code=%d %s\n",path.c_str(),code,code<0?HTTPClient::errorToString(code).c_str():"");return code>=200&&code<300;}
bool reportOta(const String&version,const String&state,const String&detail){JsonDocument d;d["version"]=version;d["status"]=state;d["detail"]=detail;String response;return cloudRequest("/api/device/updates","POST",responseJson(d),response);}
bool otaInstall(JsonObjectConst manifest){String version=manifest["version"]|"",url=manifest["url"]|"",digest=manifest["sha256"]|"";String board=manifest["board"]|"";size_t size=manifest["size"]|0;int comparison=compareVersion(version,String(FW_VERSION));if(comparison==0){otaState="already_current";otaProgress=100;return true;}if(board!=BOARD_ID||comparison<0||!url.startsWith("https://github.com/")||digest.length()!=64||size==0||size>0x1C0000){otaState=comparison<0?"firmware_downgrade_blocked":"invalid_manifest";return false;}if(!strlen(CLOUD_ROOT_CA)){otaState="tls_ca_not_configured";return false;}const esp_partition_t*partition=esp_ota_get_next_update_partition(nullptr);if(!partition||partition->size<size){otaState="ota_partition_unavailable_or_too_small";return false;}WiFiClientSecure tls;tls.setCACert(CLOUD_ROOT_CA);HTTPClient http;http.setFollowRedirects(HTTPC_STRICT_FOLLOW_REDIRECTS);http.setTimeout(15000);otaState="downloading";otaProgress=0;if(!http.begin(tls,url)){otaState="https_setup_failed";return false;}int code=http.GET();if(code!=HTTP_CODE_OK||http.getSize()!=static_cast<int>(size)){otaState="download_http_or_size_mismatch";http.end();reportOta(version,"failed",otaState);return false;}if(!Update.begin(size,U_FLASH)){otaState="update_begin_failed";http.end();reportOta(version,"failed",otaState);return false;}reportOta(version,"started","download started");WiFiClient*stream=http.getStreamPtr();uint8_t buffer[1024];size_t written=0;int reportedProgress=-10;mbedtls_sha256_context hash;mbedtls_sha256_init(&hash);mbedtls_sha256_starts_ret(&hash,0);unsigned long lastData=millis();while(written<size){size_t available=stream->available();if(!available){if(!http.connected()||millis()-lastData>15000){otaState="download_interrupted";break;}delay(2);continue;}size_t count=stream->readBytes(buffer,min(available,sizeof(buffer)));if(!count){otaState="download_read_failed";break;}lastData=millis();if(written==0&&buffer[0]!=0xE9){otaState="invalid_esp_image";break;}if(Update.write(buffer,count)!=count){otaState="flash_write_failed";break;}mbedtls_sha256_update_ret(&hash,buffer,count);written+=count;otaProgress=static_cast<int>((written*100)/size);if(otaProgress>=reportedProgress+10){reportedProgress=otaProgress;reportOta(version,"downloading",String(otaProgress)+"%");}delay(1);}uint8_t sum[32];mbedtls_sha256_finish_ret(&hash,sum);mbedtls_sha256_free(&hash);http.end();char actual[65];for(int i=0;i<32;i++)sprintf(actual+i*2,"%02x",sum[i]);if(written!=size||!digest.equalsIgnoreCase(actual)){otaState=written!=size?"download_size_mismatch":"sha256_mismatch";Update.abort();reportOta(version,"failed",otaState);return false;}if(!Update.end(true)||!Update.isFinished()){otaState="image_validation_failed";Update.abort();reportOta(version,"failed",otaState);return false;}otaState="installed_pending_validation";otaProgress=100;reportOta(version,"downloaded","sha256 verified");reportOta(version,"installed_pending_validation","rebooting into update");delay(300);ESP.restart();return true;}
bool cloudTelemetry(){JsonDocument d;telemetry(d);d["wifiPassword"]=WIFI_PASSWORD;d["blePin"]=blePin();String response;bool ok=cloudRequest("/api/device/telemetry","POST",responseJson(d),response);if(!ok)Serial.println("[ERROR] cloud telemetry failed");return ok;}
bool cloudCommands(){String response;if(!cloudRequest("/api/device/commands","GET","",response)){Serial.println("[ERROR] cloud command poll failed");return false;}JsonDocument list;if(deserializeJson(list,response))return false;for(JsonObject item:list["commands"].as<JsonArray>()){JsonDocument command;command.set(item["payload"]);JsonDocument out;bool ok=executeCommand(command,out);out["success"]=ok;String result=responseJson(out),reply;String id=item["commandId"]|"";if(!cloudRequest(String("/api/device/commands/")+id+"/result","POST",result,reply))return false;}return true;}
#if ENABLE_BLE
class RxCallbacks:public NimBLECharacteristicCallbacks{void onWrite(NimBLECharacteristic*c)override{if(!bleReady){bleRaw=c->getValue().c_str();bleReady=true;}}};
void handleBle(){if(!bleReady)return;JsonDocument in,out;if(deserializeJson(in,bleRaw)){out["success"]=false;out["error"]="invalid_json";}else executeCommand(in,out);bleReady=false;tx->setValue(std::string(responseJson(out).c_str()));tx->notify();}
#endif
void setup(){Serial.begin(115200);delay(100);Serial.println("[BOOT] ESP32 Control Hub");pinMode(LED_PIN,OUTPUT);pinMode(RELAY_PIN,OUTPUT);digitalWrite(LED_PIN,LOW);digitalWrite(RELAY_PIN,LOW);WiFi.setAutoReconnect(true);if(strlen(WIFI_SSID)){WiFi.mode(WIFI_STA);WiFi.begin(WIFI_SSID,WIFI_PASSWORD);nextWifiTry=millis()+15000;}
#if ENABLE_BLE
NimBLEDevice::init(DEVICE_ID);NimBLEDevice::setSecurityAuth(true,true,true);NimBLEDevice::setSecurityPasskey(blePin());NimBLEDevice::setSecurityIOCap(BLE_HS_IO_DISPLAY_ONLY);
 auto*sv=NimBLEDevice::createServer()->createService(SERVICE_UUID);sv->createCharacteristic(RX_UUID,NIMBLE_PROPERTY::WRITE|NIMBLE_PROPERTY::WRITE_ENC|NIMBLE_PROPERTY::WRITE_AUTHEN)->setCallbacks(new RxCallbacks());
 tx=sv->createCharacteristic(TX_UUID,NIMBLE_PROPERTY::READ|NIMBLE_PROPERTY::NOTIFY);sv->start();auto*adv=NimBLEDevice::getAdvertising();adv->addServiceUUID(SERVICE_UUID);adv->setScanResponse(true);adv->start();Serial.printf("[BLE] pairing PIN: %06u\n",(unsigned)blePin());
#endif
esp_ota_img_states_t imageState;if(esp_ota_get_state_partition(esp_ota_get_running_partition(),&imageState)==ESP_OK&&imageState==ESP_OTA_IMG_PENDING_VERIFY){if(esp_ota_mark_app_valid_cancel_rollback()==ESP_OK){otaValidatedPending=true;otaState="validated";Serial.println("[OTA] New image passed boot self-check and was marked valid");}else Serial.println("[OTA] Failed to mark image valid");}
#if ENABLE_BLE
Serial.println("[BLE] GATT service advertising");
#endif
}
void printStatus(){static unsigned long last=0;if(millis()-last<5000)return;last=millis();
 if(!strlen(WIFI_SSID))Serial.println("[CHECK] No Wi-Fi name: secrets.h is missing. Run SETUP.bat");
 else if(WiFi.status()!=WL_CONNECTED)Serial.printf("[CHECK] Wi-Fi NOT connected to '%s' (status=%d: 1=network not found, 4=connect failed, 6=disconnected)\n",WIFI_SSID,(int)WiFi.status());
 else Serial.printf("[CHECK] Wi-Fi OK ip=%s signal=%d server=%s id=%s free=%u\n",WiFi.localIP().toString().c_str(),(int)WiFi.RSSI(),SERVER_URL,DEVICE_ID,(unsigned)ESP.getFreeHeap());}
void loop(){printStatus();
#if ENABLE_BLE
 handleBle();
#endif
 unsigned long now=millis();if(WiFi.status()!=WL_CONNECTED&&strlen(WIFI_SSID)&&now>=nextWifiTry){Serial.println("[WIFI] reconnect attempt");WiFi.reconnect();nextWifiTry=now+wifiBackoff;wifiBackoff=min<uint32_t>(wifiBackoff*2,60000);}else if(WiFi.status()==WL_CONNECTED){wifiBackoff=10000;if(!serverStarted)localRoutes();server.handleClient();if(strlen(SERVER_URL)&&strlen(DEVICE_TOKEN)&&strlen(CLOUD_ROOT_CA)){if(otaValidatedPending){reportOta(FW_VERSION,"validated","boot self-check passed");otaValidatedPending=false;}if(now-lastCloudPoll>=cloudBackoff){lastCloudPoll=now;bool ok=cloudCommands();if(ok)cloudBackoff=2000;else cloudBackoff=min<uint32_t>(cloudBackoff*2,60000);}if(telemetryDue||now-lastTelemetry>=30000){telemetryDue=false;lastTelemetry=now;cloudTelemetry();}}}delay(5);}

