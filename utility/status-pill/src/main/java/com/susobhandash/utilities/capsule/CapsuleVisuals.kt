package com.susobhandash.utilities.capsule

import android.app.PendingIntent
import android.graphics.Bitmap
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontFamily

/** Resolved by the host's actual theme; standalone hosts can supply their own appearance. */
data class CapsuleAppearance(
    val container:Color=Color(0xFF1A1A1D), val ink:Color=Color(0xFFF4F4F5),
    val secondary:Color=Color(0xFFB4B4BC), val border:Color=Color(0x33FFFFFF),
    val accent:Color=Color(0xFFBCA6FF), val font:FontFamily=FontFamily.Default,
    val typography:Typography=Typography(), val backdrop:ImageBitmap?=null,
    val frosted:Boolean=false, val fontScale:Float=1f
)
data class CapsuleAction(val title:String,val intent:PendingIntent,val icon:Bitmap?=null)
data class ActivityCard(
    val id:String,val label:String,val title:String,val detail:String,
    val action:PendingIntent?=null,val progress:Float?=null,val timerEnd:Long?=null,
    val timerStart:Long?=null,val media:Boolean=false,val icon:Bitmap?=null,
    val artwork:Bitmap?=null,val actions:List<CapsuleAction> = emptyList(),val playing:Boolean=false,
    val mediaPosition:Long=0,val mediaDuration:Long=0,val mediaActions:Long=0,val activity:String?=null,val clockMetric:ClockMetric?=null,val pkg:String=""
) {
    val kind get()=activity ?: when { media->"music"; id=="charge"->"battery"; timerEnd!=null || timerStart!=null || id=="stopwatch"->"timer"; progress!=null || label.endsWith(" · Order")->"order"; id=="idle"->"idle"; else->"notification" }
}
data class CapsuleGeometry(
    val screenWidth:Int=1,val screenHeight:Int=1,
    val cameraLeft:Float=0f,val cameraTop:Float=0f,val cameraWidth:Float=1f,val cameraHeight:Float=1f,
    val compactLeft:Int=0,val compactTop:Int=0,val compactWidth:Int=1,val compactHeight:Int=1,
    val panelLeft:Int=0,val panelWidth:Int=1,val panelHeight:Int=1,val pathAvailable:Boolean=false,val bodyTop:Float=0f
)
data class CapsuleScene(
    val card:ActivityCard=ActivityCard("idle","","",""),val count:Int=0,val index:Int=0,
    val expanded:Boolean=false,val drag:Float?=null,val releaseVelocity:Float=0f,
    val largeHost:Boolean=false,val geometry:CapsuleGeometry=CapsuleGeometry(),
    val appearance:CapsuleAppearance=CapsuleAppearance(),val reduced:Boolean=false,val previewing:Boolean=false
)