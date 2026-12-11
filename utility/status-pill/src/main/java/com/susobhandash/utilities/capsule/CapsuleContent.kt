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
    onMedia:(Int)->Unit,onAction:(CapsuleAction)->Unit,onEngage:()->Unit,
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
            val h=with(density){g.cameraHeight.toDp()}
            val cameraX=with(density){(g.cameraLeft+g.cameraWidth/2-g.compactLeft).toDp()}
            val cameraW=with(density){g.cameraWidth.toDp()}+6.dp
            Box(Modifier.fillMaxSize().then(gesture)) {
                Box(Modifier.offset(y=with(density){(g.cameraTop-g.compactTop).toDp()}).fillMaxWidth().height(h).clip(RoundedCornerShape(h/2)).background(Color(0xFF07090D)).clickable(onClick=onToggle)) {
                    val colour=lerp(Color.White,accent(scene.card,a),.65f)
                    if(scene.card.kind!="idle") Row(Modifier.offset(x=(cameraX-cameraW/2-40.dp).coerceAtLeast(4.dp)).width(34.dp).height(h),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) { SourceImage(scene.card,18.dp,colour) }
                    Box(Modifier.offset(x=cameraX+cameraW/2+4.dp).width((with(density){g.compactWidth.toDp()}-cameraX-cameraW/2-10.dp).coerceAtLeast(0.dp)).height(h),contentAlignment=Alignment.CenterStart) {
                        when(scene.card.kind) {
                            "music"->PlaybackGlyph(scene.card.playing,scene.reduced,colour)
                            "timer"->Text(timerValue(scene.card,now),style=a.typography.labelMedium,fontSize=minOf(a.typography.labelMedium.fontSize.value,h.value/density.fontScale*.62f).sp,maxLines=1)
                            "battery"->Text(scene.card.title,style=a.typography.labelMedium,fontSize=minOf(a.typography.labelMedium.fontSize.value,h.value/density.fontScale*.62f).sp,fontWeight=FontWeight.SemiBold,maxLines=1)
                            "order"->Icon(Icons.Rounded.LocalShipping,"Order tracking",Modifier.size(18.dp),tint=colour)
                            "notification"->Icon(Icons.Rounded.Notifications,"Notification",Modifier.size(17.dp),tint=colour)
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
                }.clip(shape).background(a.container.copy(alpha=1f)).border(.65.dp,a.border,shape).clickable(onClick=onEngage)) {
                    if(a.frosted && a.backdrop!=null) Canvas(Modifier.fillMaxSize()) {
                        val image=a.backdrop
                        val sx=(g.panelLeft.toFloat()/g.screenWidth*image.width).roundToInt().coerceIn(0,image.width-1)
                        val sy=((g.cameraTop+g.bodyTop)/g.screenHeight*image.height).roundToInt().coerceIn(0,image.height-1)
                        val sw=(g.panelWidth.toFloat()/g.screenWidth*image.width).roundToInt().coerceIn(1,image.width-sx)
                        val sh=(size.height/g.screenHeight*image.height).roundToInt().coerceIn(1,image.height-sy)
                        drawImage(image,srcOffset=IntOffset(sx,sy),srcSize=IntSize(sw,sh),dstSize=IntSize(size.width.toInt(),size.height.toInt()))
                    }
                    Box(Modifier.padding(top=12.dp)) {
                        AnimatedContent(targetState=scene.card.id,transitionSpec={fadeIn(tween(if(scene.reduced) 0 else 220)).togetherWith(fadeOut(tween(if(scene.reduced) 0 else 160)))},label="activity") { id -> ActivityBody(if(id==scene.card.id) scene.card else cardCache[id] ?: scene.card,scene,now,onOpen,onMedia,onAction,onCollapse,onPrevious,onNext) }
                    }
                }
            }
        }
      }
    }
}
@Composable
private fun ActivityBody(card:ActivityCard,scene:CapsuleScene,now:Long,onOpen:()->Unit,onMedia:(Int)->Unit,onAction:(CapsuleAction)->Unit,onCollapse:()->Unit,onPrevious:()->Unit,onNext:()->Unit) {
    val a=scene.appearance
    val accent=accent(card,a)
    val ink=a.ink
    Column(Modifier.padding(horizontal=18.dp).padding(bottom=12.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            SourceImage(card,if(card.media) 56.dp else 42.dp,accent,preferArtwork=true,onClick=if(card.action!=null) onOpen else null)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Text(if(card.kind=="timer") card.label else if(card.kind=="battery") "Battery" else card.title,style=a.typography.titleMedium,color=ink,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.SemiBold)
                if(card.detail.isNotBlank() && card.kind!="timer" && card.kind!="battery") Text(card.detail,style=a.typography.bodySmall,color=a.secondary,maxLines=if(card.kind=="notification" || card.kind=="order") 2 else 1,overflow=TextOverflow.Ellipsis)
            }
            IconButton(onClick=onCollapse,modifier=Modifier.size(36.dp)) { Icon(Icons.Rounded.KeyboardArrowUp,"Collapse",tint=a.secondary) }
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
            "battery" -> {
                val level=card.title.filter { it.isDigit() }.toIntOrNull() ?: 0
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text(card.title,style=a.typography.displaySmall,color=ink,fontWeight=FontWeight.SemiBold)
                    Icon(Icons.Rounded.Bolt,"Charging",Modifier.size(28.dp),tint=accent)
                    Spacer(Modifier.weight(1f))
                    Text(card.detail,style=a.typography.labelSmall,color=a.secondary,maxLines=2)
                }
                LinearProgressIndicator(progress={level/100f},modifier=Modifier.fillMaxWidth().height(6.dp),color=accent,trackColor=ink.copy(alpha=.1f),gapSize=0.dp)
            }
            "timer" -> {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                    Text(timerValue(card,now),style=a.typography.displaySmall,color=ink,fontWeight=FontWeight.Medium)
                    RealActions(card,onAction,accent,ink)
                }
            }
            "order" -> {
                val eta=remember(card.title,card.detail) { Regex("\\b\\d{1,3}\\s?(?:min|mins|minutes)\\b",RegexOption.IGNORE_CASE).find("${card.title} ${card.detail}")?.value }
                if(eta!=null) Text(eta,style=a.typography.headlineMedium,fontWeight=FontWeight.SemiBold,color=ink)
                card.progress?.let { progress -> LinearProgressIndicator(progress={progress.coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(6.dp),color=accent,trackColor=ink.copy(alpha=.1f),gapSize=0.dp) }
            }
            else -> if(card.actions.isNotEmpty()) RealActions(card,onAction,accent,ink)
        }
        if(!card.media) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.End) {
            if(scene.count>1) {
                IconButton(onClick=onPrevious,modifier=Modifier.size(32.dp)) { Icon(Icons.Rounded.ChevronLeft,"Previous activity",tint=a.secondary) }
                repeat(scene.count.coerceAtMost(6)) { i -> Box(Modifier.padding(3.dp).size(if(i==scene.index) 6.dp else 4.dp).background(if(i==scene.index) accent else ink.copy(alpha=.2f),CircleShape)) }
                IconButton(onClick=onNext,modifier=Modifier.size(32.dp)) { Icon(Icons.Rounded.ChevronRight,"Next activity",tint=a.secondary) }
            }
            if(card.action!=null) IconButton(onClick=onOpen,modifier=Modifier.size(36.dp)) { Icon(Icons.Rounded.OpenInNew,"Open ${card.label}",Modifier.size(19.dp),tint=ink) }
        }
    }
}
@Composable
private fun RealActions(card:ActivityCard,onAction:(CapsuleAction)->Unit,accent:Color,ink:Color) {
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { card.actions.take(2).forEach { action ->
        FilledTonalIconButton(onClick={onAction(action)},colors=IconButtonDefaults.filledTonalIconButtonColors(containerColor=accent.copy(alpha=.18f),contentColor=ink)) {
            if(action.icon!=null) Image(action.icon.asImageBitmap(),action.title,Modifier.size(22.dp),colorFilter=androidx.compose.ui.graphics.ColorFilter.tint(ink))
            else Icon(when { action.title.contains("pause",true)->Icons.Rounded.Pause;action.title.contains("play",true)||action.title.contains("resume",true)->Icons.Rounded.PlayArrow;action.title.contains("stop",true)||action.title.contains("cancel",true)->Icons.Rounded.Stop;else->Icons.Rounded.OpenInNew },action.title)
        }
    } }
}
@Composable
private fun SourceImage(card:ActivityCard,size:Dp,accent:Color,preferArtwork:Boolean=false,onClick:(()->Unit)?=null) {
    val bitmap=if(preferArtwork) card.artwork ?: card.icon else card.icon
    Box(Modifier.size(size).clip(RoundedCornerShape(if(preferArtwork) 14.dp else 5.dp)).background(accent.copy(alpha=if(preferArtwork) .16f else 0f)).clickable(enabled=onClick!=null){onClick?.invoke()},contentAlignment=Alignment.Center) {
        if(bitmap!=null) Image(bitmap.asImageBitmap(),card.label,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        else Icon(when(card.kind){"music"->Icons.Rounded.MusicNote;"battery"->Icons.Rounded.BatteryChargingFull;"timer"->Icons.Rounded.Timer;"order"->Icons.Rounded.LocalShipping;"idle"->Icons.Rounded.Apps;else->Icons.Rounded.Notifications},card.label,Modifier.size(if(preferArtwork) size*.58f else size),tint=accent)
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
private fun timerValue(card:ActivityCard,now:Long)=when {card.timerEnd!=null->clock(card.timerEnd-now);card.timerStart!=null->clock(now-card.timerStart);else->card.title}