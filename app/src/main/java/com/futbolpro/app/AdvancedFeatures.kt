package com.futbolpro.app
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch

private val PX=Color(0xFF13A879)
private val PM get() = FutbolThemeMuted
private val PW get() = FutbolThemeInk
private val PC get() = FutbolThemeCard
private val PB get() = FutbolThemeBg

@Composable fun AdvancedHub(prefs:android.content.SharedPreferences, initialTab: String = "Equipo") {
 var tab by remember(initialTab) { mutableStateOf(initialTab) }
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
  Text("FUTBOL PRO · LAB",color=PX,fontWeight=FontWeight.Bold,fontSize=10.sp)
  Text("Centro PRO",color=PW,fontWeight=FontWeight.ExtraBold,fontSize=27.sp)
  Text("Herramientas avanzadas para tu fútbol.",color=PM,fontSize=12.sp)
  Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
   listOf("Equipo","Pizarra","GPS","Media","Conexiones").forEach { t ->
    FilterChip(selected=tab==t,onClick={tab=t},label={Text(t,fontSize=10.sp)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=PX,selectedLabelColor=PB))
   }
  }
  when(tab) {
   "Equipo" -> TeamManager(prefs)
   "Pizarra" -> TacticalBoard(prefs)
   "GPS" -> GpsPanel()
   "Media" -> MediaPanel(prefs)
   else -> ConnectionPanel(prefs)
  }
 }
}
@Composable private fun ProCard(content:@Composable ColumnScope.()->Unit) {
 Card(Modifier.fillMaxWidth().padding(vertical=5.dp),colors=CardDefaults.cardColors(containerColor=PC),shape=RoundedCornerShape(15.dp)) { Column(Modifier.padding(13.dp),content=content) }
}
@Composable private fun TeamManager(prefs:android.content.SharedPreferences) {
 var title by remember { mutableStateOf(prefs.getString("pro_team_name","Mi equipo") ?: "Mi equipo") }
 val names=remember { mutableStateListOf<String>().apply { addAll(prefs.getStringSet("pro_team_players",emptySet()) ?: emptySet()) } }
 var newName by remember { mutableStateOf("") }
 var notes by remember { mutableStateOf(prefs.getString("pro_coach_notes","") ?: "") }
 ProCard {
  Row(verticalAlignment=Alignment.CenterVertically) {
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
    Text("GESTIÓN DE PLANTILLA",color=PX,fontWeight=FontWeight.ExtraBold,fontSize=9.sp,letterSpacing=1.2.sp)
    Text("Tu equipo.\nTu estrategia.",color=PW,fontWeight=FontWeight.ExtraBold,fontSize=22.sp,lineHeight=25.sp)
    Text("Organiza jugadores y prepara tus sesiones.",color=PM,fontSize=10.sp)
   }
   Box(Modifier.size(86.dp).background(Color(0xFF123D2B),RoundedCornerShape(18.dp)),contentAlignment=Alignment.Center) {
    Canvas(Modifier.fillMaxSize().padding(8.dp)) {
     val line=Color.White.copy(alpha=.45f)
     drawRoundRect(line,topLeft=Offset(size.width*.08f,size.height*.08f),size=androidx.compose.ui.geometry.Size(size.width*.84f,size.height*.84f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),style=Stroke(1.dp.toPx()))
     drawLine(line,Offset(size.width*.5f,size.height*.08f),Offset(size.width*.5f,size.height*.92f),1.dp.toPx())
     drawCircle(line,size.minDimension*.14f,Offset(size.width*.5f,size.height*.5f),style=Stroke(1.dp.toPx()))
     listOf(.28f to .28f,.5f to .22f,.72f to .28f,.35f to .68f,.65f to .68f).forEach { (x,y) -> drawCircle(Color(0xFFB8FF70),4.dp.toPx(),Offset(size.width*x,size.height*y)) }
    }
   }
  }
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
   Column(Modifier.weight(1f).background(Color(0xFF172C25),RoundedCornerShape(10.dp)).padding(9.dp)) {
    Text("JUGADORES",color=PM,fontSize=8.sp,fontWeight=FontWeight.Bold)
    Text(names.size.toString(),color=PW,fontSize=20.sp,fontWeight=FontWeight.ExtraBold)
   }
   Column(Modifier.weight(1f).background(Color(0xFF172C25),RoundedCornerShape(10.dp)).padding(9.dp)) {
    Text("LÍMITE",color=PM,fontSize=8.sp,fontWeight=FontWeight.Bold)
    Text("30",color=PW,fontSize=20.sp,fontWeight=FontWeight.ExtraBold)
   }
  }
 }
 ProCard {
  Text("MODO ENTRENADOR",color=PX,fontWeight=FontWeight.Bold)
  OutlinedTextField(title,{title=it;prefs.edit().putString("pro_team_name",it).apply()},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Equipo")})
  Text("\${names.size} jugadores",color=PM,fontSize=11.sp)
  Row(verticalAlignment=Alignment.CenterVertically) {
   OutlinedTextField(newName,{newName=it},modifier=Modifier.weight(1f),singleLine=true,label={Text("Añadir jugador")})
   IconButton(onClick={val n=newName.trim();if(n.isNotEmpty()&&names.size<30){names.add(n);prefs.edit().putStringSet("pro_team_players",names.toSet()).apply();newName=""}}){Icon(Icons.Filled.Add,null,tint=PX)}
  }
  names.toList().forEach { n ->
   Row(verticalAlignment=Alignment.CenterVertically) {
    Text(n,color=PW,modifier=Modifier.weight(1f))
    IconButton(onClick={names.remove(n);prefs.edit().putStringSet("pro_team_players",names.toSet()).apply()}){Icon(Icons.Filled.DeleteOutline,null,tint=PM)}
   }
  }
  OutlinedTextField(notes,{notes=it;prefs.edit().putString("pro_coach_notes",it).apply()},modifier=Modifier.fillMaxWidth(),minLines=3,label={Text("Notas del entrenador")})
  Text("Los datos se guardan localmente en este dispositivo.",color=PM,fontSize=10.sp)
  OutlinedButton(
   onClick={
    val roster=buildString {
     appendLine("PLANTILLA · $title")
     appendLine("Jugadores: ${names.size}")
     names.forEachIndexed { index, player -> appendLine("${index+1}. $player") }
    }
    runCatching {
     ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
      type="text/plain"
      putExtra(Intent.EXTRA_SUBJECT,"Plantilla · $title")
      putExtra(Intent.EXTRA_TEXT,roster)
     },"Compartir plantilla"))
    }
   },
   modifier=Modifier.fillMaxWidth()
  ) {
   Icon(Icons.Filled.Share,null)
   Spacer(Modifier.width(8.dp))
   Text("Compartir plantilla")
  }
 }
}
@Composable private fun TacticalBoard(prefs:android.content.SharedPreferences) {
 val defaults=listOf(Offset(.5f,.9f),Offset(.15f,.72f),Offset(.38f,.75f),Offset(.62f,.75f),Offset(.85f,.72f),Offset(.25f,.48f),Offset(.5f,.52f),Offset(.75f,.48f),Offset(.2f,.22f),Offset(.5f,.16f),Offset(.8f,.22f))
 val players=remember {
  mutableStateListOf<Offset>().apply {
   val saved=prefs.getString("pro_tactical_positions",null)
   val restored=saved?.split(";")?.mapNotNull { part ->
    val xy=part.split(",")
    if(xy.size!=2) null else runCatching { Offset(xy[0].toFloat().coerceIn(.03f,.97f),xy[1].toFloat().coerceIn(.03f,.97f)) }.getOrNull()
   }
   addAll(if(restored?.size==11) restored else defaults)
  }
 }
 fun savePositions(){prefs.edit().putString("pro_tactical_positions",players.joinToString(";"){"${it.x},${it.y}"}).apply()}
 var selected by remember { mutableIntStateOf(-1) }
 ProCard {
  Text("PIZARRA TÁCTICA · 4-3-3",color=PX,fontWeight=FontWeight.Bold)
  Text("Diseña tu estrategia y ajusta la posición de cada jugador.",color=PM,fontSize=11.sp)
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
   listOf("1 PORTERO","4 DEFENSAS","3 MEDIOS","3 ATAQUE").forEach { item ->
    Column(Modifier.weight(1f).background(Color(0xFF172C25),RoundedCornerShape(9.dp)).padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally) {
     Text(item.substringBefore(" "),color=PX,fontWeight=FontWeight.ExtraBold,fontSize=16.sp)
     Text(item.substringAfter(" "),color=PM,fontWeight=FontWeight.Bold,fontSize=8.sp)
    }
   }
  }
  Text("Mueve los círculos para cambiar la formación.",color=PM,fontSize=10.sp)
  Canvas(Modifier.fillMaxWidth().height(360.dp).background(Color(0xFF16502F),RoundedCornerShape(12.dp)).pointerInput(Unit) {
   detectDragGestures(onDragStart={p->selected=players.indices.minByOrNull { i -> val dx=players[i].x*size.width-p.x;val dy=players[i].y*size.height-p.y;dx*dx+dy*dy } ?: -1},
    onDrag={change,delta->change.consume();if(selected>=0){val p=players[selected];players[selected]=Offset((p.x+delta.x/size.width).coerceIn(.03f,.97f),(p.y+delta.y/size.height).coerceIn(.03f,.97f))}},
    onDragEnd={selected=-1;savePositions()},onDragCancel={selected=-1})
  }) {
   val w=size.width;val h=size.height;val l=Color.White.copy(alpha=.8f)
   drawRect(l,Offset(3f,3f),androidx.compose.ui.geometry.Size(w-6,h-6),style=Stroke(2f))
   drawLine(l,Offset(3f,h/2),Offset(w-3f,h/2),2f);drawCircle(l,h*.13f,Offset(w/2,h/2),style=Stroke(2f))
   drawRect(l,Offset(w*.25f,3f),androidx.compose.ui.geometry.Size(w*.5f,h*.13f),style=Stroke(2f))
   drawRect(l,Offset(w*.25f,h*.87f),androidx.compose.ui.geometry.Size(w*.5f,h*.13f),style=Stroke(2f))
   players.forEachIndexed { i,p->drawCircle(if(i==selected)Color.White else PX,15.dp.toPx(),Offset(p.x*w,p.y*h)) }
  }
  OutlinedButton(onClick={players.clear();players.addAll(defaults);savePositions()},modifier=Modifier.fillMaxWidth()){Text("Restablecer formación")}
 }
}
@Composable private fun GpsPanel() {
 val ctx=LocalContext.current
 val lm=remember { ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager }
 val sm=remember { ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
 val steps=remember { sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) }
 var allowed by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(ctx,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED) }
 var active by remember { mutableStateOf(false) };var last by remember { mutableStateOf<Location?>(null) };var meters by remember { mutableFloatStateOf(0f) };var msg by remember { mutableStateOf("Pulsa iniciar para activar el GPS.") }
 val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){m->allowed=m.values.any{it};if(allowed)msg="Permiso concedido. Pulsa iniciar."}
 DisposableEffect(active,allowed) {
  if(active&&allowed) {
   val listener=object:LocationListener {
    override fun onLocationChanged(loc:Location){last?.let{if(loc.accuracy<35f)meters+=it.distanceTo(loc)};last=loc;msg="GPS activo · precisión aproximada \${loc.accuracy.toInt()} m"}
    @Deprecated("Deprecated") override fun onStatusChanged(p:String?,s:Int,b:Bundle?){}
    override fun onProviderEnabled(p:String){};override fun onProviderDisabled(p:String){msg="Activa el GPS del teléfono."}
   }
   val provider=listOf(LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER)
    .firstOrNull { candidate -> runCatching { lm.isProviderEnabled(candidate) }.getOrDefault(false) }
   if(provider==null) {
    msg="No hay un proveedor de ubicación disponible. Activa el GPS e inténtalo de nuevo."
    active=false
   } else {
    try { lm.requestLocationUpdates(provider,2000L,2f,listener) }
    catch(_:SecurityException) { msg="Permiso de ubicación no disponible.";active=false }
    catch(_:IllegalArgumentException) { msg="El proveedor GPS no está disponible en este dispositivo.";active=false }
    catch(_:Exception) { msg="No se pudo iniciar el GPS. Comprueba la ubicación del teléfono.";active=false }
   }
   onDispose{runCatching { lm.removeUpdates(listener) }}
  } else onDispose{}
 }
 ProCard {
  Text("SEGUIMIENTO GPS",color=PX,fontWeight=FontWeight.Bold)
  Text("Distancia aproximada durante la sesión",color=PM,fontSize=11.sp)
  Text(String.format("%.2f km",meters/1000f),color=PW,fontWeight=FontWeight.ExtraBold,fontSize=28.sp)
  Text(msg,color=PM,fontSize=10.sp)
  Button(onClick={if(!allowed)ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION)) else {if(!active){meters=0f;last=null};active=!active}},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=PX,contentColor=PB)){Text(if(active)"Detener seguimiento" else "Iniciar seguimiento")}
  if(!active&&meters>0)TextButton(onClick={meters=0f;last=null}){Text("Borrar registro")}
 }
 ProCard {
  Text("SENSORES",color=PX,fontWeight=FontWeight.Bold)
  Text(if(steps!=null)"Sensor de pasos detectado." else "No se detectó sensor de pasos compatible.",color=PW,fontSize=12.sp)
  Text("La lectura avanzada de métricas requiere calibración y pruebas específicas.",color=PM,fontSize=10.sp)
 }
}
@Composable private fun MediaPanel(prefs:android.content.SharedPreferences) {
 val ctx=LocalContext.current
 val scope=rememberCoroutineScope()
 var uploadMessage by remember { mutableStateOf("") }
 val analyses = remember { mutableStateListOf<VideoAnalysisRecord>() }
 LaunchedEffect(Unit) {
  try { analyses.clear(); analyses.addAll(SupabaseRest.getVideoAnalyses(prefs)) } catch (_: Exception) { }
 }
 val files=remember{mutableStateListOf<String>().apply{addAll(prefs.getStringSet("pro_media_uris",emptySet())?:emptySet())}}
 val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
  uris.forEach{u->try{ctx.contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){};if(!files.contains(u.toString()))files.add(u.toString())}
  prefs.edit().putStringSet("pro_media_uris",files.toSet()).apply()
 }
 ProCard {
  Text("BIBLIOTECA AUDIOVISUAL",color=PX,fontWeight=FontWeight.Bold)
  Text("Guarda tus vídeos de entrenamiento en tu biblioteca. El análisis automático todavía no está disponible.",color=PM,fontSize=11.sp)
  Button(onClick={pick.launch(arrayOf("video/*"))},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=PX,contentColor=PB)){Text("Añadir vídeos o audios")}
  Text("\${files.size} archivos guardados",color=PW)
  files.toList().forEachIndexed{i,s->
   val uri=Uri.parse(s)
   Row(verticalAlignment=Alignment.CenterVertically){
    Text("Archivo \${i+1}",color=PW,modifier=Modifier.weight(1f),fontSize=12.sp)
    TextButton(onClick={try{ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,ctx.contentResolver.getType(uri)?: "*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}catch(_:Exception){}}){Text("Abrir")}
    TextButton(onClick={scope.launch { uploadMessage="Subiendo vídeo...";uploadMessage=try{SupabaseRest.uploadVideo(ctx,uri,prefs).also { analyses.clear(); analyses.addAll(SupabaseRest.getVideoAnalyses(prefs)) }}catch(e:Exception){"Error: "+(e.message?:"No se pudo subir")}}}){Text("Subir vídeo")}
    IconButton(onClick={files.remove(s);prefs.edit().putStringSet("pro_media_uris",files.toSet()).apply()}){Icon(Icons.Filled.DeleteOutline,null,tint=PM)}
   }
  }
  if(uploadMessage.isNotBlank()) Text(uploadMessage,color=PX,fontSize=11.sp)
 }
 if (analyses.isNotEmpty()) {
  ProCard {
   Text("MIS ANÁLISIS RECIENTES",color=PX,fontWeight=FontWeight.Bold)
   analyses.take(5).forEachIndexed { index, item ->
    Text("ANÁLISIS ${index + 1} · ${item.status.uppercase()}",color=PW,fontSize=10.sp,fontWeight=FontWeight.Bold)
    if (item.report.isNotBlank()) Text(item.report,color=PM,fontSize=11.sp,lineHeight=16.sp)
    else Text("Este vídeo todavía no tiene un informe disponible.",color=PM,fontSize=10.sp)
    if (index < analyses.take(5).lastIndex) Divider(color=PM.copy(alpha=.2f))
   }
  }
 }
 ProCard {
  Text("ANÁLISIS DE VÍDEO CON IA",color=PX,fontWeight=FontWeight.Bold)
  Text("Por ahora puedes guardar y consultar tus vídeos. El análisis técnico automático se añadirá cuando exista una opción gratuita; no se gastarán créditos ni se mostrarán informes inventados.",color=PM,fontSize=11.sp)
 }
}
@Composable private fun ConnectionPanel(prefs:android.content.SharedPreferences) {
 val scope=rememberCoroutineScope()
 var email by remember { mutableStateOf(prefs.getString("sb_email","") ?: "") }
 var password by remember { mutableStateOf("") }
 var message by remember { mutableStateOf("") }
 var coachQuestion by remember { mutableStateOf("") }
 var busy by remember { mutableStateOf(false) }
 val signedIn=!prefs.getString("sb_access_token_enc",null).isNullOrBlank()
 ProCard {
  Text("CUENTA FUTBOL PRO · SUPABASE",color=PX,fontWeight=FontWeight.Bold)
  Text(if(signedIn) "Conectado: "+(prefs.getString("sb_email","") ?: "usuario") else "Crea tu cuenta o inicia sesión para guardar tus datos en la nube.",color=PM,fontSize=11.sp)
  OutlinedTextField(email,{email=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Correo electrónico")})
  OutlinedTextField(password,{password=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Contraseña (mínimo 8 caracteres)")})
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
   Button(enabled=!busy,onClick={scope.launch { busy=true;message=try{SupabaseRest.authenticate(email,password,true,prefs)}catch(e:Exception){e.message ?: "No se pudo crear la cuenta"};busy=false }},modifier=Modifier.weight(1f),colors=ButtonDefaults.buttonColors(containerColor=PX,contentColor=PB)){Text("Crear cuenta")}
   OutlinedButton(enabled=!busy,onClick={scope.launch { busy=true;message=try{SupabaseRest.authenticate(email,password,false,prefs)}catch(e:Exception){e.message ?: "No se pudo iniciar sesión"};busy=false }},modifier=Modifier.weight(1f)){Text("Entrar")}
  }
  if(signedIn) TextButton(onClick={scope.launch { SupabaseRest.signOut(prefs);message="Sesión cerrada." }}){Text("Cerrar sesión")}
  if(message.isNotBlank()) Text(message,color=PX,fontSize=11.sp)
 }
 ProCard {
  Text("SINCRONIZACIÓN EN LA NUBE",color=PX,fontWeight=FontWeight.Bold)
  Text("Guarda el perfil y el progreso de este teléfono en tu cuenta Supabase.",color=PM,fontSize=11.sp)
  Button(enabled=signedIn&&!busy,onClick={scope.launch { busy=true;message=try{SupabaseRest.syncProfile(prefs)}catch(e:Exception){e.message ?: "Error de sincronización"};busy=false }},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=PX,contentColor=PB)){Text("Sincronizar perfil y progreso")}
  OutlinedButton(enabled=signedIn&&!busy,onClick={scope.launch { busy=true;message=try{SupabaseRest.saveTraining(prefs,"Entrenamiento registrado","Sesiones completadas: "+prefs.getInt("sessions",0))}catch(e:Exception){e.message ?: "Error al guardar"};busy=false }},modifier=Modifier.fillMaxWidth()){Text("Guardar registro de entrenamiento")}
 }
 ProCard {
  Text("COACH IA · MODO GRATUITO",color=PX,fontWeight=FontWeight.Bold)
  Text("El Coach responde desde el propio teléfono usando tu posición, nivel y objetivo. No necesita créditos ni una API de pago.",color=PM,fontSize=11.sp)
  OutlinedTextField(coachQuestion,{coachQuestion=it},modifier=Modifier.fillMaxWidth(),minLines=2,label={Text("Pregunta a tu entrenador IA")})
  Button(enabled=signedIn&&!busy&&coachQuestion.isNotBlank(),onClick={scope.launch { busy=true;message=try{SupabaseRest.askCoach(prefs,coachQuestion).answer}catch(e:Exception){e.message ?: "No se pudo contactar al entrenador IA"};busy=false }},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=PX,contentColor=PB)){Text("Preguntar al Coach IA")}
  Text("Modo local gratuito: las respuestas se generan en el dispositivo.",color=PX,fontSize=10.sp)
 }
 ProCard {
  Text("ANÁLISIS AUTOMÁTICO DE VÍDEOS",color=PX,fontWeight=FontWeight.Bold)
  Text("Puedes subir tus vídeos desde la pestaña Media. El análisis de movimiento requiere conectar un motor de visión artificial; no se simularán resultados.",color=PM,fontSize=11.sp)
 }
 ProCard {
  val ctx=LocalContext.current;var on by remember{mutableStateOf(false)}
  val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->if(granted||Build.VERSION.SDK_INT<33){scheduleReminder(ctx);on=true}}
  Text("NOTIFICACIONES PROGRAMADAS",color=PX,fontWeight=FontWeight.Bold)
  Text("Activa un recordatorio que se repite aproximadamente cada 24 horas.",color=PM,fontSize=11.sp)
  Button(onClick={if(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(ctx,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)ask.launch(Manifest.permission.POST_NOTIFICATIONS) else {scheduleReminder(ctx);on=true}},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=PX,contentColor=PB)){Text(if(on)"Recordatorio activado" else "Activar recordatorio diario")}
 }
}

private fun scheduleReminder(ctx:Context) {
 val req=PeriodicWorkRequestBuilder<TrainingReminderWorker>(24,TimeUnit.HOURS).build()
 WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("futbolpro_daily_reminder",ExistingPeriodicWorkPolicy.UPDATE,req)
}
class TrainingReminderWorker(ctx:Context,params:WorkerParameters):Worker(ctx,params) {
 override fun doWork():Result {
  val nm=applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
  val channel="futbolpro_reminders"
  if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel(channel,"FUTBOL PRO",NotificationManager.IMPORTANCE_DEFAULT))
  val n=NotificationCompat.Builder(applicationContext,channel).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("FUTBOL PRO").setContentText("Revisa tu plan, calienta y entrena a tu ritmo.").setAutoCancel(true).build()
  return try{NotificationManagerCompat.from(applicationContext).notify(3107,n);Result.success()}catch(_:SecurityException){Result.success()}
 }
}
