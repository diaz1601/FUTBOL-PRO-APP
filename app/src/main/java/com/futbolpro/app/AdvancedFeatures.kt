package com.futbolpro.app
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.ContextWrapper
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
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

private tailrec fun Context.findLifecycleOwner(): LifecycleOwner? = when (this) {
 is LifecycleOwner -> this
 is ContextWrapper -> baseContext.findLifecycleOwner()
 else -> null
}

@Composable fun AdvancedHub(prefs:android.content.SharedPreferences, initialTab: String = "Equipo", onSignOut: () -> Unit = {}) {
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
   "GPS" -> GpsPanel(prefs)
   "Media" -> MediaPanel(prefs)
   else -> ConnectionPanel(prefs, onSignOut)
  }
 }
}
@Composable private fun ProCard(content:@Composable ColumnScope.()->Unit) {
 Card(Modifier.fillMaxWidth().padding(vertical=5.dp),colors=CardDefaults.cardColors(containerColor=PC),shape=RoundedCornerShape(15.dp)) { Column(Modifier.padding(13.dp),content=content) }
}
@Composable private fun TeamManager(prefs:android.content.SharedPreferences) {
 val ctx=LocalContext.current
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
@Composable private fun GpsPanel(prefs:android.content.SharedPreferences) {
 val ctx=LocalContext.current
 val sm=remember { ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
 val stepSensor=remember { sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) }
 var allowed by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(ctx,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED) }
 var stepAllowed by remember { mutableStateOf(Build.VERSION.SDK_INT<29 || ContextCompat.checkSelfPermission(ctx,Manifest.permission.ACTIVITY_RECOGNITION)==PackageManager.PERMISSION_GRANTED) }
 var stepPermissionRequested by remember { mutableStateOf(prefs.getBoolean("gps_step_permission_requested",false)) }
 var active by remember { mutableStateOf(prefs.getBoolean(GpsForegroundService.KEY_ACTIVE,false)) }
 var meters by remember { mutableFloatStateOf(prefs.getFloat(GpsForegroundService.KEY_METERS,0f)) }
 var lastSessionMeters by remember { mutableFloatStateOf(prefs.getFloat("gps_last_session_meters",0f)) }
 var lastSessionSteps by remember { mutableIntStateOf(prefs.getInt("gps_last_session_steps",0)) }
 var stepsThisSession by remember { mutableIntStateOf(prefs.getInt(GpsForegroundService.KEY_STEPS,0)) }
 var msg by remember { mutableStateOf(if(active)"Seguimiento GPS activo en segundo plano." else "Pulsa iniciar para activar el seguimiento.") }
 val history=remember { mutableStateListOf<String>().apply { addAll((prefs.getString("gps_activity_history","") ?: "").lines().filter { it.isNotBlank() }.take(20)) } }
 val askLocation=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){m->
  allowed=m.values.any{it}
  if(allowed)msg="Permiso concedido. Pulsa iniciar."
  else msg="Se necesita permiso de ubicación para registrar el recorrido."
 }
 val askSteps=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
  stepPermissionRequested=true
  prefs.edit().putBoolean("gps_step_permission_requested",true).apply()
  stepAllowed=granted
  try {
   meters=0f;stepsThisSession=0
   ContextCompat.startForegroundService(ctx,Intent(ctx,GpsForegroundService::class.java).setAction(GpsForegroundService.ACTION_START))
   active=true
   msg=if(granted)"GPS y pasos activos en segundo plano." else "GPS activo en segundo plano; contador de pasos desactivado."
  } catch(_:Exception) { msg="No se pudo iniciar el GPS. Comprueba los permisos y vuelve a intentarlo." }
 }
 LaunchedEffect(active) {
  while(active) {
   meters=prefs.getFloat(GpsForegroundService.KEY_METERS,meters)
   stepsThisSession=prefs.getInt(GpsForegroundService.KEY_STEPS,stepsThisSession)
   val serviceActive=prefs.getBoolean(GpsForegroundService.KEY_ACTIVE,false)
   if(!serviceActive) {
    active=false
    lastSessionMeters=prefs.getFloat("gps_last_session_meters",0f)
    lastSessionSteps=prefs.getInt("gps_last_session_steps",0)
    history.clear()
    history.addAll((prefs.getString("gps_activity_history","") ?: "").lines().filter { it.isNotBlank() }.take(20))
    msg="Seguimiento detenido. La sesión quedó guardada."
   }
   kotlinx.coroutines.delay(1000)
  }
 }
 ProCard {
  Text("SEGUIMIENTO DE ACTIVIDAD",color=PX,fontWeight=FontWeight.Bold)
  Text("El GPS continúa registrando tu recorrido aunque minimices la app. Una notificación permanente indica cuándo está activo.",color=PM,fontSize=11.sp)
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   Column(Modifier.weight(1f).background(Color(0xFF172C25),RoundedCornerShape(10.dp)).padding(10.dp)){Text("DISTANCIA",color=PM,fontSize=9.sp,fontWeight=FontWeight.Bold);Text(String.format(java.util.Locale.getDefault(),"%.2f km",meters/1000f),color=PW,fontWeight=FontWeight.ExtraBold,fontSize=22.sp)}
   Column(Modifier.weight(1f).background(Color(0xFF172C25),RoundedCornerShape(10.dp)).padding(10.dp)){Text("PASOS",color=PM,fontSize=9.sp,fontWeight=FontWeight.Bold);Text(stepsThisSession.toString(),color=PW,fontWeight=FontWeight.ExtraBold,fontSize=22.sp)}
  }
  Text(msg,color=PM,fontSize=10.sp)
  Button(onClick={
   if(!allowed)askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))
   else if(!active) {
    if(GpsPermissionPolicy.shouldRequestStepPermission(stepSensor!=null,stepAllowed,stepPermissionRequested,Build.VERSION.SDK_INT)) {
     askSteps.launch(Manifest.permission.ACTIVITY_RECOGNITION)
    } else {
     try {
      meters=0f;stepsThisSession=0
      ContextCompat.startForegroundService(ctx,Intent(ctx,GpsForegroundService::class.java).setAction(GpsForegroundService.ACTION_START))
      active=true
      msg="GPS activo en segundo plano. Puedes cambiar de pantalla."
     } catch(_:Exception) { msg="No se pudo iniciar el GPS. Comprueba los permisos y vuelve a intentarlo." }
    }
   } else {
    try {
     ctx.startService(Intent(ctx,GpsForegroundService::class.java).setAction(GpsForegroundService.ACTION_STOP))
     msg="Guardando sesión..."
    } catch(_:Exception) { msg="No se pudo detener el seguimiento. Inténtalo de nuevo." }
   }
  },modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=PX,contentColor=PB)){
   Text(if(active)"Detener y guardar sesión" else "Iniciar seguimiento")
  }
  if(!active&&(lastSessionMeters>0f||lastSessionSteps>0))Text("Última sesión: "+String.format(java.util.Locale.getDefault(),"%.2f",lastSessionMeters/1000f)+" km · "+lastSessionSteps+" pasos",color=PM,fontSize=11.sp)
  if(!stepAllowed&&Build.VERSION.SDK_INT>=29)Text("Permite el acceso a actividad física para contar pasos.",color=PM,fontSize=10.sp)
 }
 ProCard {
  Text("HISTORIAL DE ACTIVIDAD",color=PX,fontWeight=FontWeight.Bold)
  if(history.isEmpty())Text("Tus sesiones guardadas aparecerán aquí.",color=PM,fontSize=11.sp)
  else history.forEachIndexed{index,record->
   val fields=record.split("|");val timestamp=fields.getOrNull(0)?.toLongOrNull()?:0L;val count=fields.getOrNull(1)?.toIntOrNull()?:0;val distance=fields.getOrNull(2)?.toIntOrNull()?:0
   val date=if(timestamp>0)java.text.SimpleDateFormat("dd/MM/yyyy · HH:mm",java.util.Locale.getDefault()).format(java.util.Date(timestamp)) else "Sesión guardada"
   Column(Modifier.fillMaxWidth().padding(vertical=7.dp)){Text(date,color=PW,fontSize=11.sp,fontWeight=FontWeight.Bold);Text(count.toString()+" pasos · "+String.format(java.util.Locale.getDefault(),"%.2f",distance/1000f)+" km",color=PM,fontSize=11.sp)}
   if(index<history.lastIndex)HorizontalDivider(color=PM.copy(alpha=.2f))
  }
  if(history.isNotEmpty())TextButton(onClick={history.clear();lastSessionMeters=0f;lastSessionSteps=0;prefs.edit().remove("gps_activity_history").remove("gps_last_session_meters").remove("gps_last_session_steps").remove("gps_last_session_at").apply()}){Text("Borrar historial")}
 }
 ProCard {
  Text("SENSORES",color=PX,fontWeight=FontWeight.Bold)
  Text(if(stepSensor!=null)"Sensor de pasos disponible." else "Este dispositivo no tiene un sensor de pasos compatible.",color=PW,fontSize=11.sp)
  Text("El seguimiento GPS usa un servicio de primer plano de Android. El conteo de pasos depende del sensor y puede pausarse cuando el sistema suspende la pantalla.",color=PM,fontSize=10.sp)
 }
}
@Composable private fun MediaPanel(prefs:android.content.SharedPreferences) {
 val ctx=LocalContext.current
 val scope=rememberCoroutineScope()
 var uploadMessage by remember { mutableStateOf("") }
 var mediaMessage by remember { mutableStateOf("") }
 var analysisLoadMessage by remember { mutableStateOf("") }
 var analysisDialogPath by remember { mutableStateOf<String?>(null) }
 var analyzingPath by remember { mutableStateOf<String?>(null) }
 var analysisActionMessage by remember { mutableStateOf("") }
 val analyses = remember { mutableStateListOf<VideoAnalysisRecord>() }
 LaunchedEffect(Unit) {
  try {
   analyses.clear()
   analyses.addAll(SupabaseRest.getVideoAnalyses(prefs))
   analysisLoadMessage = ""
  } catch (_: Exception) {
   analysisLoadMessage = "No se pudieron cargar los análisis guardados. Comprueba tu conexión e inténtalo de nuevo."
  }
 }
 val files=remember{mutableStateListOf<String>().apply{addAll(prefs.getStringSet("pro_media_uris",emptySet())?:emptySet())}}
 val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
  if(uris.isEmpty())return@rememberLauncherForActivityResult
  val persistedUris=ctx.contentResolver.persistedUriPermissions.mapTo(mutableSetOf()){it.uri.toString()}
  val selection=MediaPermissionPolicy.select(
   selectedUris=uris.map{it.toString()},
   savedUris=files.toSet(),
   persistedUris=persistedUris
  ){value->
   try{ctx.contentResolver.takePersistableUriPermission(Uri.parse(value),Intent.FLAG_GRANT_READ_URI_PERMISSION);true}
   catch(_:SecurityException){false}
   catch(_:IllegalArgumentException){false}
  }
  files.addAll(selection.acceptedUris)
  prefs.edit().putStringSet("pro_media_uris",files.toSet()).apply()
  mediaMessage = if (selection.failedCount == 0) {
   "Vídeos guardados en tu biblioteca."
  } else {
   "No se pudieron guardar ${selection.failedCount} archivo(s): el proveedor no permitió conservar el acceso. Puedes volver a seleccionarlos."
  }
 }
 ProCard {
  Text("BIBLIOTECA AUDIOVISUAL",color=PX,fontWeight=FontWeight.Bold)
  Text("Guarda tus vídeos de entrenamiento en tu biblioteca y solicita un análisis manual cuando lo necesites. Antes de enviar un vídeo, verás una confirmación sobre el posible coste.",color=PM,fontSize=11.sp)
  Button(onClick={pick.launch(arrayOf("video/*"))},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=PX,contentColor=PB)){Text("Añadir vídeos")}
  Text("\${files.size} archivos guardados",color=PW)
  if(mediaMessage.isNotBlank()) Text(mediaMessage,color=PM,fontSize=10.sp)
  files.toList().forEachIndexed{i,s->
   val uri=Uri.parse(s)
   Row(verticalAlignment=Alignment.CenterVertically){
    Text("Archivo \${i+1}",color=PW,modifier=Modifier.weight(1f),fontSize=12.sp)
    TextButton(onClick={try{ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,ctx.contentResolver.getType(uri)?: "*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}catch(_:Exception){mediaMessage="No se pudo abrir este archivo. Vuelve a seleccionarlo desde el almacenamiento del dispositivo."}}){Text("Abrir")}
    TextButton(onClick={scope.launch { uploadMessage="Subiendo vídeo...";uploadMessage=try{SupabaseRest.uploadVideo(ctx,uri,prefs).also { analyses.clear(); analyses.addAll(SupabaseRest.getVideoAnalyses(prefs)) }}catch(e:Exception){"Error: "+(e.message?:"No se pudo subir")}}}){Text("Subir vídeo")}
    IconButton(onClick={files.remove(s);prefs.edit().putStringSet("pro_media_uris",files.toSet()).apply();if(!files.contains(s))runCatching{ctx.contentResolver.releasePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}}){Icon(Icons.Filled.DeleteOutline,null,tint=PM)}
   }
  }
  if(uploadMessage.isNotBlank()) Text(uploadMessage,color=PX,fontSize=11.sp)
 }
 if (analysisLoadMessage.isNotBlank()) {
  Text(analysisLoadMessage,color=PM,fontSize=10.sp,lineHeight=15.sp)
 }
 if (analyses.isNotEmpty()) {
  ProCard {
   Text("MIS ANÁLISIS RECIENTES",color=PX,fontWeight=FontWeight.Bold)
   analyses.take(5).forEachIndexed { index, item ->
    Text("ANÁLISIS ${index + 1} · ${item.status.uppercase()}",color=PW,fontSize=10.sp,fontWeight=FontWeight.Bold)
    if (item.report.isNotBlank()) Text(item.report,color=PM,fontSize=11.sp,lineHeight=16.sp)
    else Text("Este vídeo todavía no tiene un informe disponible.",color=PM,fontSize=10.sp)
    if (item.status.equals("uploaded", ignoreCase = true)) {
     TextButton(
      enabled=analyzingPath==null,
      onClick={analysisDialogPath=item.storagePath}
     ) { Text(if(analyzingPath==item.storagePath) "Analizando..." else "Analizar vídeo") }
    }
    if (index < analyses.take(5).lastIndex) HorizontalDivider(color=PM.copy(alpha=.2f))
   }
  }
 }
 if (analysisActionMessage.isNotBlank()) {
  Text(analysisActionMessage,color=if(analysisActionMessage.startsWith("Análisis completado")) PX else PM,fontSize=11.sp)
 }
 analysisDialogPath?.let { selectedPath ->
  AlertDialog(
   onDismissRequest={if(analyzingPath==null)analysisDialogPath=null},
   title={Text("Confirmar análisis de vídeo")},
   text={Text("El vídeo se enviará a OpenAI para generar un informe técnico. El uso de la API puede generar cargos en la cuenta configurada, según el vídeo y el material procesado. No se enviará nada si cancelas.")},
   confirmButton={
    TextButton(enabled=analyzingPath==null,onClick={
     val path=selectedPath
     analysisDialogPath=null
     analyzingPath=path
     analysisActionMessage="Enviando el vídeo y preparando el análisis..."
     scope.launch {
      try {
       SupabaseRest.analyzeVideo(path,prefs)
       analysisActionMessage="Análisis completado y guardado en tu historial."
       try {
        analyses.clear()
        analyses.addAll(SupabaseRest.getVideoAnalyses(prefs))
       } catch (_: Exception) {
        analysisActionMessage="El análisis se guardó, pero no se pudo actualizar la lista. Vuelve a entrar en Media para cargarlo."
       }
      } catch(e:Exception) {
       analysisActionMessage=e.message ?: "No se pudo completar el análisis."
      } finally {
       analyzingPath=null
      }
     }
    }) { Text("Enviar y analizar") }
   },
   dismissButton={
    TextButton(onClick={analysisDialogPath=null}) { Text("Cancelar") }
   }
  )
 }
 ProCard {
  Text("ANÁLISIS DE VÍDEO",color=PX,fontWeight=FontWeight.Bold)
  Text("Los vídeos se guardan sin analizarlos automáticamente. Si eliges Analizar vídeo, primero verás una confirmación sobre el posible coste del servicio.",color=PM,fontSize=11.sp)
 }
}
@Composable private fun ConnectionPanel(prefs:android.content.SharedPreferences, onSignOut: () -> Unit) {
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
  OutlinedTextField(
   value=password,
   onValueChange={password=it},
   modifier=Modifier.fillMaxWidth(),
   singleLine=true,
   label={Text("Contraseña (mínimo 8 caracteres)")},
   visualTransformation=androidx.compose.ui.text.input.PasswordVisualTransformation()
  )
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
   Button(enabled=!busy,onClick={scope.launch { busy=true;message=try{SupabaseRest.authenticate(email,password,true,prefs)}catch(e:Exception){e.message ?: "No se pudo crear la cuenta"};busy=false }},modifier=Modifier.weight(1f),colors=ButtonDefaults.buttonColors(containerColor=PX,contentColor=PB)){Text("Crear cuenta")}
   OutlinedButton(enabled=!busy,onClick={scope.launch { busy=true;message=try{SupabaseRest.authenticate(email,password,false,prefs)}catch(e:Exception){e.message ?: "No se pudo iniciar sesión"};busy=false }},modifier=Modifier.weight(1f)){Text("Entrar")}
  }
  if(signedIn) TextButton(onClick=onSignOut){Text("Cerrar sesión")}
  if(message.isNotBlank()) Text(message,color=PX,fontSize=11.sp)
 }
 ProCard {
  Text("SINCRONIZACIÓN EN LA NUBE",color=PX,fontWeight=FontWeight.Bold)
  Text("Guarda el perfil y el progreso de este teléfono en tu cuenta Supabase.",color=PM,fontSize=11.sp)
  Button(enabled=signedIn&&!busy,onClick={scope.launch { busy=true;message=try{SupabaseRest.syncProfile(prefs)}catch(e:Exception){e.message ?: "Error de sincronización"};busy=false }},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=PX,contentColor=PB)){Text("Sincronizar perfil y progreso")}
  OutlinedButton(enabled=signedIn&&!busy,onClick={scope.launch { busy=true;message=try{SupabaseRest.saveTraining(prefs,"Entrenamiento registrado","Sesiones completadas: "+prefs.getInt("sessions",0))}catch(e:Exception){e.message ?: "Error al guardar"};busy=false }},modifier=Modifier.fillMaxWidth()){Text("Guardar registro de entrenamiento")}
 }

 ProCard {
  Text("ANÁLISIS AUTOMÁTICO DE VÍDEOS",color=PX,fontWeight=FontWeight.Bold)
  Text("Puedes subir tus vídeos desde la pestaña Media. El análisis de movimiento requiere conectar un motor de visión artificial; no se simularán resultados.",color=PM,fontSize=11.sp)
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
