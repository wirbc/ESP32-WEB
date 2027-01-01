export const PAGE = `<!doctype html><html lang="th"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>ESP32 Control Hub</title>
<style>
:root{color-scheme:light dark;--bg:#eef2ef;--card:#fff;--fg:#10231b;--dim:#5b6f65;--line:#d3ded8;--on:#0b7a53}
@media(prefers-color-scheme:dark){:root{--bg:#0c1712;--card:#14231c;--fg:#e7f1ec;--dim:#93a89d;--line:#294036;--on:#2aa877}}
body{margin:0;background:var(--bg);color:var(--fg);font:16px/1.6 system-ui,"Noto Sans Thai",sans-serif}
main{max-width:1120px;margin:auto;padding:24px}h1{font-size:24px;margin:0 0 20px}h2{font-size:17px;margin:0 0 12px}
#auth{max-width:380px;margin:40px auto}#app{display:grid;grid-template-columns:320px minmax(0,1fr);gap:24px;align-items:start}
@media(max-width:760px){#app{grid-template-columns:1fr}main{padding:14px}}
section{background:var(--card);border:1px solid var(--line);border-radius:12px;padding:22px;margin-bottom:20px}
input,button{box-sizing:border-box;width:100%;font:inherit;color:inherit;background:var(--card);border:1px solid var(--line);border-radius:8px;padding:11px 14px;margin:6px 0}
button{cursor:pointer}button.on{background:var(--on);border-color:var(--on);color:#fff}button:focus-visible,input:focus-visible{outline:3px solid var(--on)}[hidden]{display:none!important}
.two{display:grid;grid-template-columns:1fr 1fr;gap:14px}.two button{padding:22px}
#devs button{text-align:left}#devs button.sel{border:2px solid var(--on)}small{display:block;color:var(--dim)}.tag{color:var(--on);font-weight:700}
table{width:100%;border-collapse:collapse;font-size:14px}td{border-top:1px solid var(--line);padding:11px 8px;vertical-align:top}td:first-child{white-space:nowrap}tr.use{color:var(--on);font-weight:700}
</style></head><body><main><h1>ESP32 Control Hub</h1>
<section id="auth"><input id="email" type="email" placeholder="อีเมล" autocomplete="username">
<input id="pass" type="password" placeholder="รหัสผ่าน (12 ตัวขึ้นไป)" autocomplete="current-password">
<button id="login">เข้าสู่ระบบ</button></section>
<div id="app" hidden><aside>
<section><h2>บอร์ดของฉัน</h2><div id="devs"></div></section>
<section><h2>Wi-Fi ของบอร์ด</h2><div id="wifi">-</div><div>รหัส Wi-Fi: <b id="wpass">••••••••</b></div><button id="show">แสดง / ซ่อนรหัส</button></section>
<section><h2>Bluetooth</h2><button id="ble">เชื่อมต่อ Bluetooth</button><div>รหัสจับคู่: <b id="pin">••••••</b></div><button id="showpin">แสดง / ซ่อนรหัสจับคู่</button><small id="blest">ใช้ได้ใน Chrome หรือ Edge บนคอมและ Android</small></section>
<button id="out">ออกจากระบบ</button></aside><div>
<section><h2>ควบคุม</h2><div id="info">กำลังโหลด...</div><div class="two"><button id="led">ไฟ LED (GPIO 2)</button><button id="relay">รีเลย์ (GPIO 4)</button></div>
<div>เซอร์โว GPIO 13: <b id="deg">90</b>°<input id="servo" type="range" min="0" max="180" value="90"></div></section>
<section><h2>ผังขา ESP32 DevKit</h2><div style="overflow-x:auto"><table id="pins"></table></div></section>
</div></div><p id="msg" role="status"></p></main>
<script>
const $=id=>document.getElementById(id);let token="",state={},devices=[],sel="",rx=null,pinShown=false;
try{token=localStorage.getItem("t")||""}catch(e){}
async function api(path,body){
  const r=await fetch(path,{method:body?"POST":"GET",headers:{"content-type":"application/json",authorization:"Bearer "+token},body:body&&JSON.stringify(body)});
  const d=await r.json();
  if(r.status===401&&token){logout()}
  if(!r.ok)throw new Error(d.message||d.error);return d}
function logout(){hide();token="";try{localStorage.removeItem("t")}catch(e){}$("auth").hidden=false;$("app").hidden=true}
const when=t=>new Date(t.replace(" ","T")+"Z");
function drawDevices(){
  const newest=devices.reduce((a,b)=>a&&a.created_at>b.created_at?a:b,null);
  $("devs").replaceChildren(...devices.map(x=>{const b=document.createElement("button");if(x.id===sel)b.className="sel";
    const on=x.last_seen&&Date.now()-when(x.last_seen)<90000;
    const add=(tag,text,cls)=>{const e=document.createElement(tag);e.textContent=text;if(cls)e.className=cls;b.append(e)};
    add("b",(on?"🟢 ":"🔴 ")+x.name+" ");add("span",x===newest?"บอร์ดใหม่":"บอร์ดเก่า",x===newest?"tag":"");
    add("small",x.id);add("small","เพิ่มเมื่อ "+when(x.created_at).toLocaleString("th-TH",{dateStyle:"medium",timeStyle:"short"}));
    b.onclick=()=>{sel=x.id;state={};hide();drawDevices();refresh().catch(()=>{})};return b}))}
async function loadDevices(){devices=(await api("/api/devices")).devices;if(!devices.some(x=>x.id===sel))sel=devices.length?devices.reduce((a,b)=>a.created_at>b.created_at?a:b).id:"";drawDevices()}
async function start(){
  await loadDevices();$("auth").hidden=true;$("app").hidden=false;
  if(sel)await refresh();else $("info").textContent="ยังไม่มีอุปกรณ์ ให้รัน SETUP.bat ก่อน"}
function hide(){shown=false;pinShown=false;$("wpass").textContent="••••••••";$("pin").textContent="••••••"}
async function refresh(){
  const id=sel;if(!token||!id)return;
  const d=await api("/api/devices/"+encodeURIComponent(id)+"/status");state=d.telemetry||{};
  $("info").textContent=(d.online?"🟢 ออนไลน์":"🔴 ออฟไลน์")+(d.telemetry?" · สัญญาณ "+state.rssi+" dBm · เปิดมา "+state.uptime+" วิ":"");
  for(const k of ["led","relay"])$(k).className=state[k]?"on":"";
  $("wifi").textContent=state.ssid?state.ssid+" · IP "+state.ip+" · MAC "+state.mac:"รอข้อมูลจากบอร์ด";drawPins()}
const PINS=[
[0,"เข้า/ออก, ADC, Touch","ปุ่ม BOOT ห้ามดึงลง GND ตอนเปิดเครื่อง"],[1,"TX0 ส่งข้อมูล USB","สงวนไว้"],[2,"เข้า/ออก, ADC, Touch","ไฟ LED บนบอร์ด (ระบบใช้)"],[3,"RX0 รับข้อมูล USB","สงวนไว้"],
[4,"เข้า/ออก, ADC, Touch","รีเลย์ (ระบบใช้)"],[5,"เข้า/ออก, SPI CS","มีผลตอนบูต"],["6-11","ต่อกับหน่วยความจำภายใน","ห้ามใช้"],[12,"เข้า/ออก, ADC, Touch","ห้ามดึงขึ้นตอนบูต"],
[13,"เข้า/ออก, ADC, Touch","เซอร์โว (ค่าในหน้าเว็บ)"],[14,"เข้า/ออก, ADC, Touch",""],[15,"เข้า/ออก, ADC, Touch","มีผลตอนบูต"],[16,"เข้า/ออก, RX2",""],[17,"เข้า/ออก, TX2",""],
[18,"เข้า/ออก, SPI SCK",""],[19,"เข้า/ออก, SPI MISO",""],[21,"เข้า/ออก, I2C SDA",""],[22,"เข้า/ออก, I2C SCL",""],[23,"เข้า/ออก, SPI MOSI",""],
[25,"เข้า/ออก, ADC, DAC",""],[26,"เข้า/ออก, ADC, DAC",""],[27,"เข้า/ออก, ADC, Touch",""],[32,"เข้า/ออก, ADC, Touch",""],[33,"เข้า/ออก, ADC, Touch",""],
[34,"รับเข้าอย่างเดียว, ADC","ไม่มี pull-up"],[35,"รับเข้าอย่างเดียว, ADC","ไม่มี pull-up"],["36 (VP)","รับเข้าอย่างเดียว, ADC","ไม่มี pull-up"],["39 (VN)","รับเข้าอย่างเดียว, ADC","ไม่มี pull-up"]];
function drawPins(){
  $("pins").replaceChildren(...PINS.map(([n,can,note])=>{
    const p=(state.pins||{})[n];let now=p?["","ส่งออก","รับเข้า","PWM","เซอร์โว"][p.m]+" = "+p.v:"ว่าง";
    if(n===2)now="ส่งออก = "+(state.led?1:0);if(n===4)now="ส่งออก = "+(state.relay?1:0);
    const tr=document.createElement("tr");if(p||n===2||n===4)tr.className="use";
    for(const t of ["GPIO "+n,can+(note?" · "+note:""),now]){const td=document.createElement("td");td.textContent=t;tr.append(td)}
    return tr}))}
let shown=false;
$("show").onclick=async()=>{shown=!shown;if(!shown){$("wpass").textContent="••••••••";return}
  try{const d=await api("/api/devices/"+encodeURIComponent(sel)+"/wifi");$("wpass").textContent=d.password===null?"ยังไม่มีข้อมูล":d.password}catch(e){$("msg").textContent=e.message}};
async function send(cmd){
  try{if(rx){await rx.writeValueWithResponse(new TextEncoder().encode(JSON.stringify({...cmd,commandId:crypto.randomUUID()})));$("msg").textContent="ส่งคำสั่งทาง Bluetooth แล้ว"}
    else{await api("/api/devices/"+encodeURIComponent(sel)+"/command",cmd);$("msg").textContent="ส่งคำสั่งแล้ว"}}
  catch(e){$("msg").textContent="ผิดพลาด: "+e.message}}
$("ble").onclick=async()=>{
  if(!navigator.bluetooth){$("blest").textContent="เบราว์เซอร์นี้ไม่รองรับ Bluetooth";return}
  try{const d=await navigator.bluetooth.requestDevice({filters:[{services:["7b4e0001-9c1a-4e83-a801-312a1770aa01"]}]});
    const g=await d.gatt.connect();rx=await(await g.getPrimaryService("7b4e0001-9c1a-4e83-a801-312a1770aa01")).getCharacteristic("7b4e0002-9c1a-4e83-a801-312a1770aa01");
    $("blest").textContent="เชื่อมต่อแล้ว: "+d.name+" (คำสั่งจะส่งทาง Bluetooth)";
    d.addEventListener("gattserverdisconnected",()=>{rx=null;$("blest").textContent="Bluetooth หลุดแล้ว กลับไปใช้เว็บ"})}
  catch(e){$("blest").textContent="เชื่อมต่อไม่ได้: "+e.message}};
$("showpin").onclick=()=>{pinShown=!pinShown;$("pin").textContent=pinShown?(state.blePin||"ยังไม่มีข้อมูล"):"••••••"};
for(const k of ["led","relay"])$(k).onclick=()=>{state[k]=!state[k];$(k).className=state[k]?"on":"";send({command:k,value:state[k]})};
$("servo").oninput=()=>$("deg").textContent=$("servo").value;
$("servo").onchange=()=>send({command:"servo",pin:13,angle:Number($("servo").value)});
$("login").onclick=async()=>{try{
  const d=await api("/api/auth/login",{email:$("email").value,password:$("pass").value});
  token=d.accessToken;try{localStorage.setItem("t",token)}catch(e){}$("msg").textContent="";await start()}
  catch(e){$("msg").textContent="เข้าสู่ระบบไม่ได้: "+e.message}};
if(token)start().catch(()=>{});
setInterval(()=>{if(token)loadDevices().then(refresh).catch(()=>{})},5000);
</script></body></html>`;
