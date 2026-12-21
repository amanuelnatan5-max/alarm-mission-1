package com.missionalarm.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.missionalarm.app.services.WorkoutMusicService
import com.missionalarm.app.ui.theme.*
import java.time.LocalDate

private data class Move(val name:String,val sets:Int,val reps:String,val rest:Int,val cue:String)
private data class Plan(val title:String,val focus:String,val moves:List<Move>,val deload:Boolean=false)
private fun plan(date:LocalDate):Plan {
    val day=(date.dayOfYear-1).coerceIn(0,364)%7
    val week=(date.dayOfYear-1).coerceIn(0,364)/7+1
    val deload=week%4==0
    val level=when(week){in 1..4->0;in 5..8->1;in 9..13->2;in 14..26->3;else->4}
    val legs=listOf(Move("Bodyweight squat",3,"12",60,"Feet shoulder-width; sit back, keep heels down, stand tall."),Move("Reverse lunge",3,"10 each leg",60,"Step back softly and lower under control."),Move("Single-leg calf raise",3,"12 each",45,"Pause at the top and lower slowly."),Move("Glute bridge",3,"15",45,"Brace your core; lift hips without arching."))
    val arms=listOf(Move("Push-up",3,"8–12",75,"Keep a straight body line; lower chest between hands."),Move("Close-grip push-up",3,"6–10",75,"Keep elbows close to ribs."),Move("Self-resisted biceps curl",3,"12 each",45,"Use the opposite hand to resist each curl."),Move("Wrist curl / reverse wrist curl",2,"15 each",30,"Use the other hand as gentle resistance."))
    val core=listOf(Move("Dead bug",3,"10 each side",45,"Keep lower back down; extend opposite arm and leg."),Move("Reverse crunch",3,"12",45,"Curl pelvis toward ribs without swinging."),Move("Calf raise",3,"20",30,"Use full range and pause at the top."))
    val selected=when(day){0->Triple("Lower body A","Legs · calves",legs);1->Triple("Chest & arms A","Chest · biceps · triceps · forearms",arms);2->Triple("Core & lower body","Abs · legs · calves",core+legs.take(1));3->Triple("Recovery","Rest · easy walk · mobility",emptyList<Move>());4->Triple("Lower body B","Legs · calves",legs.reversed());5->Triple("Chest & arms B","Chest · arms · forearms",arms.reversed());else->Triple("Recovery","Rest and gentle mobility",emptyList<Move>())}
    val moves=selected.third.map { m ->
        val reps=if(m.reps.all{it.isDigit()}) (m.reps.toInt()+if(level>=2) level-1 else 0).toString() else m.reps
        m.copy(sets=if(deload) maxOf(2,m.sets-1) else m.sets,reps=reps,rest=if(deload)m.rest+15 else m.rest)
    }.let { list -> if(level>=3 && (day==1||day==5)) list.map { if(it.name=="Push-up") it.copy(name="Decline push-up",cue="Feet on a low stable step; keep your body straight.") else it } else list }
    return Plan(if(deload) selected.first+" · Deload" else selected.first,selected.second,moves,deload)
}
private const val PREFS="mission_alarm_workouts"
private fun playlist(c:android.content.Context)=c.getSharedPreferences(PREFS,0).getString("playlist","")!!.split("\n").filter{it.isNotBlank()}
private fun music(c:android.content.Context,action:String){c.startService(Intent(c,WorkoutMusicService::class.java).setAction(action))}

@Composable
fun WorkoutScreen(onBack:()->Unit) {
    val c=LocalContext.current
    var date by remember { mutableStateOf(if(LocalDate.now().year==2027) LocalDate.now() else LocalDate.of(2027,1,1)) }
    val p=remember(date){plan(date)}
    var refresh by remember { mutableIntStateOf(0) }
    val tracks=remember(refresh){playlist(c)}
    val prefs=c.getSharedPreferences(PREFS,0)
    var stopOnFinish by remember { mutableStateOf(prefs.getBoolean("stop_music",true)) }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
        if(uris.isNotEmpty()){uris.forEach{try{c.contentResolver.takePersistableUriPermission(it,Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){}};prefs.edit().putString("playlist",uris.joinToString("\n"){it.toString()}).apply();refresh++}
    }
    val done=remember(date,refresh){p.moves.count{prefs.getBoolean(date.toString()+":"+it.name,false)}}
    Column(Modifier.fillMaxSize().background(MissionBlack).padding(16.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Back",tint=MissionWhite)};Column{Text("2027 WORKOUT",color=MissionRed);Text("TRAINING LOG",color=MissionWhite,style=MaterialTheme.typography.titleLarge)}}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text(date.toString(),color=MissionWhite);Row{TextButton(onClick={date=date.minusDays(1).coerceAtLeast(LocalDate.of(2027,1,1))}){Text("PREV")};TextButton(onClick={date=date.plusDays(1).coerceAtMost(LocalDate.of(2027,12,31))}){Text("NEXT")}}}
        Card(colors=CardDefaults.cardColors(containerColor=MissionCharcoal)){Column(Modifier.fillMaxWidth().padding(14.dp)){Text(p.title,color=MissionWhite,style=MaterialTheme.typography.headlineSmall);Text(p.focus,color=MissionSteel);LinearProgressIndicator(progress={if(p.moves.isEmpty())1f else done.toFloat()/p.moves.size},modifier=Modifier.fillMaxWidth());Text(if(p.moves.isEmpty())"Recovery day" else done.toString()+" / "+p.moves.size+" completed",color=MissionWhite);if(p.deload)Text("DELOAD WEEK · reduce effort",color=MissionAmber)}}
        if(p.moves.isEmpty()) Text("Recovery: easy walk, gentle ankle/hip/wrist mobility, and good sleep.",color=MissionWhite,modifier=Modifier.padding(12.dp))
        else LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){items(p.moves,key={it.name}){m->val checked=remember(date,refresh,m.name){prefs.getBoolean(date.toString()+":"+m.name,false)};Card(colors=CardDefaults.cardColors(containerColor=MissionSurface)){Row(Modifier.fillMaxWidth().padding(10.dp),verticalAlignment=Alignment.Top){Checkbox(checked=checked,onCheckedChange = { v ->prefs.edit().putBoolean(date.toString()+":"+m.name,v).apply();refresh++ }) };Column{Text(m.name,color=MissionWhite);Text(m.sets.toString()+" sets · "+m.reps+" reps · "+m.rest+"s rest",color=MissionRed);Text(m.cue,color=MissionSteel,style=MaterialTheme.typography.bodySmall)}}}}}
        if(p.moves.isNotEmpty()) Text(if(done==p.moves.size)"WORKOUT COMPLETE" else "Skipped exercises remain incomplete.",color=if(done==p.moves.size)MissionGreen else MissionSteel)
        Card(colors=CardDefaults.cardColors(containerColor=MissionCharcoal)){Column(Modifier.fillMaxWidth().padding(10.dp)){Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.MusicNote,null,tint=MissionRed);Text(" PLAYLIST · "+tracks.size+" TRACKS",color=MissionWhite);Spacer(Modifier.weight(1f));TextButton(onClick={picker.launch(arrayOf("audio/*"))}){Text("SELECT")}}
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){IconButton(onClick={music(c,WorkoutMusicService.PREVIOUS)}){Icon(Icons.Default.SkipPrevious,null,tint=MissionWhite)};IconButton(onClick={music(c,WorkoutMusicService.TOGGLE)}){Icon(Icons.Default.PlayArrow,null,tint=MissionWhite)};IconButton(onClick={music(c,WorkoutMusicService.NEXT)}){Icon(Icons.Default.SkipNext,null,tint=MissionWhite)}}
            Text("Playback runs in one persistent service; changing exercises or screens does not recreate it.",color=MissionSteel,style=MaterialTheme.typography.bodySmall)
            Row(verticalAlignment=Alignment.CenterVertically){Text("Stop music when workout ends",color=MissionWhite,modifier=Modifier.weight(1f));Switch(checked=stopOnFinish,onCheckedChange = { v -> stopOnFinish=v; prefs.edit().putBoolean("stop_music",v).apply() })}
            Button(onClick={if(stopOnFinish)music(c,WorkoutMusicService.STOP);onBack()},modifier=Modifier.fillMaxWidth(),enabled=done==p.moves.size||p.moves.isEmpty()){Text("FINISH WORKOUT")}}}
    }
}
