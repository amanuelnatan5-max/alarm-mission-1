package com.missionalarm.app.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.missionalarm.app.R

class WorkoutMusicService:Service(){
 companion object{const val TOGGLE="workout.toggle";const val NEXT="workout.next";const val PREVIOUS="workout.previous";const val STOP="workout.stop";private const val PREFS="mission_alarm_workouts";private const val CHANNEL="workout_music"}
 private var player:MediaPlayer?=null;private var tracks:List<String> = emptyList();private var index=0;private val audio by lazy{getSystemService(AUDIO_SERVICE) as AudioManager}
 override fun onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26)getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL,"Workout music",NotificationManager.IMPORTANCE_LOW));val p=getSharedPreferences(PREFS,0);tracks=p.getString("playlist","")!!.split("\n").filter{it.isNotBlank()};index=p.getInt("music_index",0);if(tracks.isNotEmpty())prepare(p.getInt("music_position",0),false)}
 override fun onStartCommand(i:Intent?,flags:Int,startId:Int):Int{when(i?.action){TOGGLE->if(player?.isPlaying==true)pause()else if(player==null)prepare(0,true)else resume();NEXT->next(1);PREVIOUS->next(-1);STOP->{savePosition();player?.release();player=null;stopForeground(STOP_FOREGROUND_REMOVE);stopSelf()}};if(player!=null)startForeground(4207,notification());return START_STICKY}
 private fun prepare(pos:Int,play:Boolean){if(tracks.isEmpty())return;player?.release();player=null;try{player=MediaPlayer().apply{setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());setDataSource(this@WorkoutMusicService,Uri.parse(tracks[index.coerceIn(0,tracks.lastIndex)]));setOnPreparedListener{if(pos>0)it.seekTo(pos);if(play)resume()};setOnCompletionListener{next(1)};prepareAsync()}}catch(_:Exception){player?.release();player=null}}
 private fun resume(){val p=player?:return;@Suppress("DEPRECATION") val granted=audio.requestAudioFocus({change->if(change<=0)pause()},AudioManager.STREAM_MUSIC,AudioManager.AUDIOFOCUS_GAIN)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;if(granted)try{p.start()}catch(_:Exception){}}
 private fun pause(){try{player?.pause();savePosition()}catch(_:Exception){}}
 private fun next(d:Int){if(tracks.isEmpty())return;index=(index+d+tracks.size)%tracks.size;save(0);prepare(0,true)}
 private fun savePosition(){save(try{player?.currentPosition?:0}catch(_:Exception){0})}
 private fun save(pos:Int){getSharedPreferences(PREFS,0).edit().putInt("music_index",index).putInt("music_position",pos).apply()}
 private fun action(a:String,id:Int)=PendingIntent.getService(this,id,Intent(this,WorkoutMusicService::class.java).setAction(a),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
 private fun notification()=NotificationCompat.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_alarm_notification).setContentTitle("Mission Alarm · Workout music").setContentText("Workout playlist playing").setOngoing(true).setOnlyAlertOnce(true).addAction(0,"Previous",action(PREVIOUS,1)).addAction(0,"Play / pause",action(TOGGLE,2)).addAction(0,"Next",action(NEXT,3)).build()
 override fun onDestroy(){savePosition();player?.release();player=null;super.onDestroy()}
 override fun onBind(i:Intent?):IBinder?=null
}
