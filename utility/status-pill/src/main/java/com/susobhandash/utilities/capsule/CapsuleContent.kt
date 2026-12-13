package com.susobhandash.utilities.capsule

import android.media.session.PlaybackState
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlin.math.*

@Composable
internal fun CapsuleContent(
    scene:CapsuleScene,onToggle:()->Unit,onCollapse:()->Unit,onPrevious:()->Unit,onNext:()->Unit,onOpen:()->Unit,
    onMedia:(Int)->Unit,onAction:(CapsuleAction)->Unit,onDismissNotice:(String)->Unit={},onEngage:()->Unit,
    onProgress:(Float)->Unit,onSettled:(Boolean)->Unit,onDragStart:()->Unit,onDrag:(Float,Float)->Unit,onDragEnd:(Float,Boolean)->Unit
) {
    val morph=remember { Animatable(scene.drag ?: 0f) }
    val latestSettled by rememberUpdatedState(onSettled)
    LaunchedEffect(scene.expanded,scene.drag,scene.reduced) {
        if(!scene.largeHost) return@LaunchedEffect
        if(scene.drag!=null) morph.snapTo(scene.drag)
        else {
            val target=if(scene.expanded) 1f else 0f
            if(scene.reduced || !android.animation.ValueAnimator.areAnimatorsEnabled()) morph.snapTo(target)
            else {
                val base=if(scene.expanded) 460 else 360
                val distance=abs(target-morph.value)
                val duration=(base*(.45f+.55f*distance)/(1+abs(scene.releaseVelocity)*.06f)).roundToInt().coerceIn(220,base)
                // Deliberate local timing; global settings are untouched and disabled motion is honored.
                kotlinx.coroutines.withContext(object:androidx.compose.ui.MotionDurationScale { override val scaleFactor=1f }) {
                    morph.animateTo(target,tween(duration,easing=CubicBezierEasing(.22f,0f,.12f,1f)))
                }
            }
            latestSettled(scene.expanded)
        }
    }
    val p=morph.value.coerceIn(0f,1f)
    if(scene.largeHost) SideEffect { onProgress(p) }
    val g=scene.geometry;val density=LocalDensity.current;val a=scene.appearance
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(scene.card.id) { while(true){now=System.currentTimeMillis();delay(1000)} }
    val cardCache=remember { LinkedHashMap<String,ActivityCard>() }
    SideEffect { cardCache[scene.card.id]=scene.card;if(cardCache.size>6) cardCache.remove(cardCache.keys.first()) }
    val gesture=Modifier.pointerInput(Unit) {
        awaitPointerEventScope { while(true){val e=awaitPointerEvent(PointerEventPass.Initial);if(e.changes.any { it.changedToDownIgnoreConsumed() }) onEngage()} }
    }.pointerInput(Unit) {
        val tracker=VelocityTracker()
        detectDragGestures(onDragStart={tracker.resetTracking();onDragStart()},onDragCancel={onDragEnd(0f,true)},onDragEnd={onDragEnd(tracker.calculateVelocity().y,false)}) { change,amount -> tracker.addPosition(change.uptimeMillis,change.position);change.consume();onDrag(amount.x,amount.y) }
    }
    MaterialTheme(typography=a.typography) {
      CompositionLocalProvider(LocalContentColor provides if(scene.largeHost) a.ink else Color.White) {
        if(!scene.largeHost) {
            val card = scene.card
            val cameraWidth = with(density){ g.cameraWidth.toDp() }
            val h = with(density){ g.cameraHeight.toDp() } + 6.dp
            val wide = with(density){ g.compactWidth.toDp() }
            val target = when {
                scene.previewing -> wide
                card.kind == "idle" -> maxOf(wide, cameraWidth + 8.dp)
                else -> wide
            }
            val width by animateDpAsState(target,tween(if(scene.reduced) 0 else 320,easing=FastOutSlowInEasing),label="Camera pill width")
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter) {
                Row(Modifier.offset(y=with(density){(g.cameraTop-g.compactTop).toDp()}-3.dp)
                    .width(width).height(h).clip(CircleShape).background(Color(0xFF07090D))
                    .clickable(onClick=onToggle),verticalAlignment=Alignment.CenterVertically) {
                    val colour=accent(card,a)
                    Box(Modifier.weight(1f).clip(CircleShape),contentAlignment=Alignment.Center) {
                        AnimatedContent(targetState=card.id,transitionSpec={
                            val ms=if(scene.reduced) 0 else 240
                            (slideInVertically(tween(ms)){it}+fadeIn(tween(ms))).togetherWith(slideOutVertically(tween(ms)){-it}+fadeOut(tween(ms)))
                        },label="Pending app") { id ->
                            val source=if(id==card.id) card else cardCache[id]
                            if(source?.kind=="battery") ChargingGlyph(scene.reduced,colour)
                            else if(source!=null && source.kind!="idle") SourceImage(source,19.dp,accent(source,a))
                        }
                    }
                    Spacer(Modifier.width(cameraWidth+16.dp))
                    Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                        when(card.kind) {
                            "music" -> PlaybackGlyph(card.playing,scene.reduced,colour)
                            "timer" -> Text(timerValue(card,now),style=a.typography.labelSmall,maxLines=1)
                            "call" -> Text(if(card.timerStart!=null) timerValue(card,now) else "Call",style=a.typography.labelSmall,maxLines=1)
                            "recording" -> if(card.timerStart!=null || card.clockMetric!=null) Text(timerValue(card,now),color=Color(0xFFED766C),style=a.typography.labelSmall,maxLines=1) else PlaybackGlyph(true,scene.reduced,Color(0xFFED766C))
                            "idle" -> Unit
                            else -> Text(if(card.kind=="battery") card.title else if(card.kind=="camera") "Camera" else card.label,
                                color=if(card.kind=="battery") colour else Color.White,style=a.typography.labelSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        } else {
            val shape=RoundedCornerShape(28.dp)
            Box(Modifier.fillMaxSize().then(gesture)) {
                Box(Modifier.fillMaxSize().graphicsLayer {
                    alpha=p;scaleX=.86f+.14f*p;scaleY=.62f+.38f*p
                    translationY=(1-p)*(-14).dp.toPx();transformOrigin=androidx.compose.ui.graphics.TransformOrigin(.5f,0f)
                }.clip(shape).background(a.container.copy(alpha=1f)).border(.65.dp,a.border,shape).clickable(enabled=scene.expanded && !scene.card.media && (scene.card.action!=null || scene.card.id=="stopwatch" || scene.card.pkg.isNotBlank()),onClick=onOpen)) {
                    if(a.frosted && a.backdrop!=null) Canvas(Modifier.fillMaxSize()) {
                        val image=a.backdrop
                        val sx=(g.panelLeft.toFloat()/g.screenWidth*image.width).roundToInt().coerceIn(0,image.width-1)
                        val sy=((g.cameraTop+g.bodyTop)/g.screenHeight*image.height).roundToInt().coerceIn(0,image.height-1)
                        val sw=(g.panelWidth.toFloat()/g.screenWidth*image.width).roundToInt().coerceIn(1,image.width-sx)
                        val sh=(size.height/g.screenHeight*image.height).roundToInt().coerceIn(1,image.height-sy)
                        drawImage(image,srcOffset=IntOffset(sx,sy),srcSize=IntSize(sw,sh),dstSize=IntSize(size.width.toInt(),size.height.toInt()))
                    }
                    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                        AnimatedContent(targetState=scene.card.id,transitionSpec={fadeIn(tween(if(scene.reduced) 0 else 220)).togetherWith(fadeOut(tween(if(scene.reduced) 0 else 160)))},label="activity") { id -> ActivityBody(if(id==scene.card.id) scene.card else cardCache[id] ?: scene.card,scene,now,onOpen,onMedia,onAction,onDismissNotice,onCollapse,onPrevious,onNext) }
                    }
                }
            }
        }
      }
    }
}
@Composable
private fun ActivityBody(card:ActivityCard,scene:CapsuleScene,now:Long,onOpen:()->Unit,onMedia:(Int)->Unit,onAction:(CapsuleAction)->Unit,onDismissNotice:(String)->Unit,onCollapse:()->Unit,onPrevious:()->Unit,onNext:()->Unit) {
    val a=scene.appearance
    val accent=accent(card,a)
    val ink=a.ink
    val gutter=if(scene.count>1) 32.dp else 14.dp
    val canOpen = scene.expanded && (card.media || card.action != null || card.id == "stopwatch" || card.pkg.isNotBlank())
    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
      Column(Modifier.fillMaxWidth().padding(horizontal=gutter),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            Row(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(enabled=canOpen,onClick=onOpen).padding(vertical=2.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                SourceImage(card,if(card.media) 44.dp else 32.dp,accent,preferArtwork=card.media)
                Column(Modifier.weight(1f)) {
                    val hasTimer = card.kind=="timer" || (card.kind=="recording" && (card.timerStart!=null || card.clockMetric!=null))
                    Text(if(hasTimer) timerValue(card,now) else card.title.ifBlank { card.label },style=a.typography.titleMedium,color=ink,maxLines=1,overflow=TextOverflow.Ellipsis)
                    val subtitle = when(card.kind) {
                        "timer" -> card.label
                        "recording" -> if(hasTimer) card.title.ifBlank { card.label } else card.detail.ifBlank { card.label }
                        else -> card.detail
                    }
                    if(subtitle.isNotBlank()) Text(subtitle,style=a.typography.bodySmall,color=a.secondary,maxLines=if(card.media) 1 else 2,overflow=TextOverflow.Ellipsis)
                }
            }
            if(card.id=="stopwatch") {
                FilledTonalIconButton(onClick={CapsuleRuntime.stopwatchControl?.invoke(true)},colors=IconButtonDefaults.filledTonalIconButtonColors(containerColor=accent.copy(alpha=.18f),contentColor=ink)) { Icon(Icons.Rounded.Flag,"Record lap") }
                FilledTonalIconButton(onClick={CapsuleRuntime.stopwatchControl?.invoke(false)},colors=IconButtonDefaults.filledTonalIconButtonColors(containerColor=accent.copy(alpha=.18f),contentColor=ink)) { Icon(if(card.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,if(card.playing) "Pause" else "Resume") }
            } else if(card.kind=="timer" || card.kind=="recording") {
                RealActions(card,onAction,accent,ink)
            } else if(card.kind=="notification") {
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    if(card.actions.isNotEmpty()) RealActions(card,onAction,accent,ink,maxCount=1)
                    FilledTonalIconButton(onClick={onDismissNotice(card.id)},colors=IconButtonDefaults.filledTonalIconButtonColors(containerColor=accent.copy(alpha=.18f),contentColor=ink)) {
                        Icon(Icons.Rounded.Close,"Dismiss notification")
                    }
                }
            }
        }
        when(card.kind) {
            "music" -> {
                val duration=card.mediaDuration
                val fraction=if(duration>0) card.mediaPosition.toFloat()/duration else 0f
                val smooth by animateFloatAsState(fraction,tween(if(scene.reduced) 0 else 850,easing=LinearEasing),label="playback position")
                if(duration>0) {
                    LinearProgressIndicator(progress={smooth.coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(3.dp),color=accent,trackColor=ink.copy(alpha=.1f),gapSize=0.dp)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) { Text(clock(card.mediaPosition),style=a.typography.labelSmall,color=a.secondary);Text(clock(duration),style=a.typography.labelSmall,color=a.secondary) }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(22.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically) {
                    IconButton(onClick={onMedia(-1)},enabled=card.mediaActions and PlaybackState.ACTION_SKIP_TO_PREVIOUS!=0L) { Icon(Icons.Rounded.SkipPrevious,"Previous track",Modifier.size(28.dp),tint=ink.copy(alpha=if(card.mediaActions and PlaybackState.ACTION_SKIP_TO_PREVIOUS!=0L) 1f else .3f)) }
                    FilledIconButton(onClick={onMedia(0)},enabled=card.mediaActions and (PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE)!=0L,modifier=Modifier.size(50.dp),colors=IconButtonDefaults.filledIconButtonColors(containerColor=accent,contentColor=contrastInk(accent))) {
                        Icon(if(card.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,if(card.playing) "Pause" else "Play",Modifier.size(28.dp))
                    }
                    IconButton(onClick={onMedia(1)},enabled=card.mediaActions and PlaybackState.ACTION_SKIP_TO_NEXT!=0L) { Icon(Icons.Rounded.SkipNext,"Next track",Modifier.size(28.dp),tint=ink.copy(alpha=if(card.mediaActions and PlaybackState.ACTION_SKIP_TO_NEXT!=0L) 1f else .3f)) }
                }
            }
            else -> Unit
        }
      }
      if(scene.count>1) {
          IconButton(onClick=onPrevious,modifier=Modifier.align(Alignment.CenterStart).width(32.dp)) { Icon(Icons.Rounded.ChevronLeft,"Previous activity",tint=a.secondary) }
          IconButton(onClick=onNext,modifier=Modifier.align(Alignment.CenterEnd).width(32.dp)) { Icon(Icons.Rounded.ChevronRight,"Next activity",tint=a.secondary) }
      }
    }
}
@Composable
private fun RealActions(card:ActivityCard,onAction:(CapsuleAction)->Unit,accent:Color,ink:Color,maxCount:Int=2) {
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { card.actions.take(maxCount).forEach { action ->
        FilledTonalIconButton(onClick={onAction(action)},colors=IconButtonDefaults.filledTonalIconButtonColors(containerColor=accent.copy(alpha=.18f),contentColor=ink)) {
            if(action.icon!=null) Image(action.icon.asImageBitmap(),action.title,Modifier.size(22.dp),colorFilter=androidx.compose.ui.graphics.ColorFilter.tint(ink))
            else Icon(when { action.title.contains("pause",true)->Icons.Rounded.Pause;action.title.contains("play",true)||action.title.contains("resume",true)->Icons.Rounded.PlayArrow;action.title.contains("stop",true)||action.title.contains("cancel",true)->Icons.Rounded.Stop;action.title.contains("lap",true)->Icons.Rounded.Flag;else->Icons.Rounded.MoreHoriz },action.title)
        }
    } }
}
@Composable
private fun SourceImage(card:ActivityCard,size:Dp,accent:Color,preferArtwork:Boolean=false) {
    val bitmap=if(preferArtwork) card.artwork ?: card.icon else card.icon
    Box(Modifier.size(size).clip(RoundedCornerShape(if(preferArtwork) 14.dp else 5.dp)).background(accent.copy(alpha=if(preferArtwork) .16f else 0f)),contentAlignment=Alignment.Center) {
        if(bitmap!=null) Image(bitmap.asImageBitmap(),card.label,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        else Icon(when(card.kind){"music"->Icons.Rounded.MusicNote;"battery"->Icons.Rounded.BatteryChargingFull;"timer"->Icons.Rounded.Timer;"order"->Icons.Rounded.LocalShipping;"call"->Icons.Rounded.Call;"camera"->Icons.Rounded.CameraAlt;"recording"->Icons.Rounded.Mic;"idle"->Icons.Rounded.Apps;else->Icons.Rounded.Notifications},card.label,Modifier.size(if(preferArtwork) size*.58f else size),tint=accent)
    }
}
@Composable
private fun ChargingGlyph(reduced:Boolean,colour:Color) {
    val fill = remember { Animatable(0f) }
    LaunchedEffect(reduced) {
        if(reduced) fill.snapTo(1f) else fill.animateTo(1f,tween(850,easing=FastOutSlowInEasing))
    }
    Box(Modifier.size(24.dp,14.dp).clip(RoundedCornerShape(4.dp)).background(colour.copy(alpha=.24f))
        .semantics { contentDescription="Charging" },contentAlignment=Alignment.CenterStart) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fill.value).background(colour))
        Icon(Icons.Rounded.Bolt,null,Modifier.align(Alignment.Center).size(13.dp),tint=Color(0xFF13271B))
    }
}
@Composable
private fun PlaybackGlyph(playing:Boolean,reduced:Boolean,colour:Color) {
    if(!playing || reduced) { Icon(if(playing) Icons.Rounded.GraphicEq else Icons.Rounded.Pause,if(playing) "Playing" else "Paused",Modifier.size(20.dp),tint=colour);return }
    val transition=rememberInfiniteTransition(label="playing indicator")
    val phase by transition.animateFloat(0f,6.283f,infiniteRepeatable(tween(1500,easing=LinearEasing)),label="playback activity")
    Canvas(Modifier.size(22.dp,16.dp).semantics { contentDescription="Playback active" }) {
        repeat(4) { i -> val h=size.height*(.25f+.65f*abs(sin(phase+i*1.1f))); val x=(i+.5f)*size.width/4; drawLine(colour,Offset(x,(size.height-h)/2),Offset(x,(size.height+h)/2),strokeWidth=size.width/9,cap=androidx.compose.ui.graphics.StrokeCap.Round) }
    }
}
private fun accent(card:ActivityCard,a:CapsuleAppearance)=when(card.kind){"battery"->Color(0xFF5ED7A2);"timer"->Color(0xFFFFB56B);"order"->Color(0xFF75B7FF);else->a.accent}
private fun contrastInk(c:Color)=if((c.red*.299+c.green*.587+c.blue*.114)>.55) Color(0xFF101419) else Color.White
private fun clock(ms:Long):String { val s=(ms/1000).coerceAtLeast(0);return "%d:%02d".format(s/60,s%60) }
private fun timerValue(card:ActivityCard,now:Long)=when {card.clockMetric!=null->clock(card.clockMetric.valueMs());card.timerEnd!=null->clock(card.timerEnd-now);card.timerStart!=null->clock(now-card.timerStart);else->card.title}