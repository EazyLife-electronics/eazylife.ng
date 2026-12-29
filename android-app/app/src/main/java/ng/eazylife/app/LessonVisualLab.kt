package ng.eazylife.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val LabWire = Color(0xFF58736C)
private val LabLive = Color(0xFF078B75)
private val LabPale = Color(0xFFE8F4F0)
private val LabAmber = Color(0xFFFFB547)

/** Native schematic motifs and interactive behavioural models for STEM modules 1–29. */
@Composable
internal fun GenericLessonLab(module: Int) {
    var input by remember(module) { mutableStateOf(55f) }
    var powered by remember(module) { mutableStateOf(true) }
    val t = lessonTopic(module)
    Text(t[0], color = Brand.muted, fontSize = 12.sp, lineHeight = 17.sp)
    LessonSchematic(module, powered, input / 100f)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(t[1], color = Brand.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(t[2], color = Brand.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(t[3], color = Brand.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = powered, onClick = { powered = true }, label = { Text("ON") })
        FilterChip(selected = !powered, onClick = { powered = false }, label = { Text("OFF") })
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(t[4], color = Brand.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text("${input.roundToInt()}%", color = Brand.teal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
    Slider(value = input, onValueChange = { input = it }, valueRange = 0f..100f)
    val outputs = lessonOutput(module, input, powered)
    Column(Modifier.fillMaxWidth().background(Brand.pale, RoundedCornerShape(12.dp)).padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("LIVE SIMULATION", color = Brand.teal, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        outputs.forEach { (a,b) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(a, color = Brand.muted, fontSize = 12.sp)
                Text(b, color = Brand.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    Text("Educational behavioural model, not SPICE simulation. Component tolerances, parasitics, faults and device-specific limits are not fully modelled. Follow the lesson wiring notes and datasheets before building.", color = Brand.muted, fontSize = 10.sp, lineHeight = 14.sp)
}

private fun lessonTopic(n: Int): List<String> = when(n) {
1 -> listOf("Potentiometer → ADC → PWM → LED","POT","ARDUINO","LED","Potentiometer position")
2 -> listOf("Identify component terminals, polarity and measurement path","SUPPLY","COMPONENT","METER","Applied test level")
3 -> listOf("Voltage, current and resistance in a closed DC loop","DC SOURCE","RESISTIVE LOAD","RETURN","Supply level")
4 -> listOf("Series resistor limits LED current; divider provides a signal","SUPPLY","RESISTOR","LED / SIGNAL","Applied voltage")
5 -> listOf("Forward-biased diode conducts; reverse-biased diode blocks","SOURCE","DIODE","LOAD","Forward drive")
6 -> listOf("Capacitor stores charge and releases it through a load","SOURCE","CAPACITOR","LOAD","Charge level")
7 -> listOf("Inductor stores energy in a magnetic field","SWITCH","INDUCTOR","LOAD / DIODE","Switch duty")
8 -> listOf("A control signal switches a separately powered load","CONTROL","TRANSISTOR","POWER LOAD","Control drive")
9 -> listOf("Feedback sets amplifier gain and output response","INPUT","OP-AMP","OUTPUT","Input signal")
10 -> listOf("555 timing network charges and discharges a capacitor","TIMING R","555 TIMER","PULSE OUT","Timing control")
11 -> listOf("Rectifier → smoothing capacitor → regulator → DC load","AC INPUT","RECTIFY / FILTER","REGULATED DC","Load demand")
12 -> listOf("Battery cells, fuse and BMS form a protected power path","CELL PACK","FUSE / BMS","SYSTEM LOAD","Load demand")
13 -> listOf("PCB pads, solder joints and copper tracks form connections","PAD","SOLDER JOINT","TRACK","Joint quality")
14 -> listOf("Probe and instrument measure a changing electrical signal","TEST POINT","PROBE / ADC","WAVEFORM","Signal amplitude")
15 -> listOf("Sensor divider voltage is measured by the controller ADC","SENSOR","DIVIDER","MCU ADC","Sensor response")
16 -> listOf("Digital devices exchange data over I²C, SPI or UART","SENSOR","SERIAL BUS","CONTROLLER","Bus activity")
17 -> listOf("Controller samples inputs, processes firmware and drives outputs","GPIO / ADC","MICROCONTROLLER","PWM / GPIO","Input level")
18 -> listOf("Real-time controller cycles through states and deadlines","EVENTS","STATE MACHINE","ACTUATORS","System demand")
19 -> listOf("PWM drives an H-bridge; feedback closes the motor speed loop","PWM","H-BRIDGE","DC MOTOR","Speed command")
20 -> listOf("Robot coordinates sensors, controller logic and actuators","SENSORS","ROBOT MCU","MOTORS","Task input")
21 -> listOf("Navigation combines sensor readings and motion estimates","RANGE SENSORS","LOCALISATION","PATH / MOTION","Obstacle input")
22 -> listOf("IoT device publishes sensor data over a network","IOT SENSOR","WI-FI / MQTT","DASHBOARD","Network activity")
23 -> listOf("Logic-gate inputs combine to produce a digital output","INPUT A","LOGIC GATE","OUTPUT Y","Input A level")
24 -> listOf("Combinational logic maps input bits to sum and carry","INPUT BITS","LOGIC NETWORK","SUM / CARRY","Input combination")
25 -> listOf("Clocked flip-flop stores a bit between clock edges","D / J / K","FLIP-FLOP","STORED Q","Data input")
26 -> listOf("Controller scans keys and drives a numeric or text display","KEYPAD","MCU","DISPLAY","Display value")
27 -> listOf("Digital code becomes a stepped analogue voltage","DIGITAL CODE","DAC NETWORK","ANALOGUE OUT","Digital input")
28 -> listOf("Requirements flow into architecture, prototype and verification","NEED","DESIGN / BUILD","VERIFIED PRODUCT","Requirement progress")
else -> listOf("Applied project integrates sensing, processing and actuation","REAL WORLD","SYSTEM","PROJECT OUTPUT","Project input")
}

private fun lessonOutput(n:Int, v:Float, on:Boolean):List<Pair<String,String>> {
 val x=v/100f
 if(!on) return listOf("System state" to "OFF","Output" to "0 / inactive","Signal path" to "Disabled")
 return when(n) {
 1 -> listOf("Wiper voltage" to "${"%.2f".format(x*5)} V","ADC reading" to "${(x*1023).roundToInt()} / 1023","PWM command" to "${(x*255).roundToInt()} / 255","LED model brightness" to "${v.roundToInt()}%")
 3,4,5 -> listOf("Applied voltage" to "${"%.2f".format(x*5)} V","Output level" to "${v.roundToInt()}%","Current path" to if(x>0) "Conducting (ideal)" else "No drive")
 6 -> listOf("Charge fraction" to "${v.roundToInt()}%","Stored energy trend" to "${(x*x*100).roundToInt()}%","Capacitor" to if(x>0.99f) "Near charged" else "Charging")
 7,8,19 -> listOf("PWM duty" to "${v.roundToInt()}%","Average drive" to "${"%.2f".format(x*5)} V (ideal)","Load" to if(x==0f) "Stopped" else "Driven")
 9 -> listOf("Input signal" to "${"%.2f".format(x*2)} V","Illustrative gain" to "2.0×","Ideal output" to "${"%.2f".format(x*4)} V")
 10 -> listOf("Timing control" to "${v.roundToInt()}%","Pulse frequency trend" to "${(1+x*99).roundToInt()} Hz","Output" to if(x>0) "Oscillating" else "Stopped")
 11 -> listOf("Load demand" to "${v.roundToInt()}%","Regulator headroom" to "${"%.2f".format(5-x*1.5)} V (model)","Output rail" to "5 V target")
 12 -> listOf("Load demand" to "${v.roundToInt()}%","Runtime index" to "${(100-v).roundToInt()}%","Protection path" to "Fuse + BMS")
 13 -> listOf("Inspection score" to "${v.roundToInt()} / 100","Joint status" to if(x>0.7f) "Good (model)" else "Inspect / rework")
 14 -> listOf("Signal amplitude" to "${"%.2f".format(x*5)} V","ADC display" to "${(x*1023).roundToInt()}","Measurement" to "Illustrative")
 15 -> listOf("Sensor response" to "${v.roundToInt()}%","Divider output" to "${"%.2f".format(x*5)} V","10-bit ADC" to "${(x*1023).roundToInt()} / 1023")
 16,22 -> listOf("Bus activity" to "${v.roundToInt()}%","Data activity" to "${(x*100).roundToInt()}%","Link" to "Connected (model)")
 17,18 -> listOf("Input level" to "${v.roundToInt()}%","Controller state" to if(x>0.5f) "ACTIVE" else "IDLE","Output command" to "${(x*255).roundToInt()} / 255")
 20,21 -> listOf("Sensor input" to "${v.roundToInt()}%","Navigation state" to if(x>0.65f) "AVOID / REPLAN" else "MOVE / TRACK","Motor command" to "${v.roundToInt()}%")
 23,24 -> listOf("Input A" to if(x>0.5f) "HIGH (1)" else "LOW (0)","Input B" to "HIGH (1)","AND output" to if(x>0.5f) "HIGH (1)" else "LOW (0)")
 25 -> listOf("D input" to if(x>0.5f) "1" else "0","Stored Q" to if(x>0.5f) "1 (after clock)" else "0","Clock" to "Rising-edge model")
 26 -> listOf("Display value" to (x*99).roundToInt().toString().padStart(2,'0'),"Segments active" to "${(x*7).roundToInt()} / 7","Interface" to "MCU → display")
 27 -> listOf("Digital code" to "${(x*255).roundToInt()} / 255","Resolution" to "8-bit model","Analogue output" to "${"%.3f".format(x*5)} V")
 28,29 -> listOf("Task progress" to "${v.roundToInt()}%","Verification coverage" to "${v.roundToInt()}%","Readiness" to if(x>=0.8f) "Review evidence" else "In development")
 else -> listOf("Input" to "${v.roundToInt()}%","Output" to "${v.roundToInt()}%","State" to "Active")
 }
}

@Composable
private fun LessonSchematic(module:Int, powered:Boolean, level:Float) {
 val live=if(powered) LabLive else LabWire.copy(alpha=0.35f)
 Canvas(Modifier.fillMaxWidth().paper().height(154.dp).background(Color(0xFFF7FAF9),RoundedCornerShape(14.dp)).padding(6.dp)) {
  val sx=size.width/640f; val sy=size.height/220f
  fun p(x:Float,y:Float)=Offset(x*sx,y*sy)
  fun line(a:Float,b:Float,c:Float,d:Float,col:Color=live,w:Float=5f)=drawLine(col,p(a,b),p(c,d),strokeWidth=w*sx,cap=StrokeCap.Round)
  fun block(x:Float,y:Float,w:Float,h:Float,col:Color){drawRoundRect(col,p(x,y),Size(w*sx,h*sy),CornerRadius(14*sx,14*sy));drawRoundRect(LabWire,p(x,y),Size(w*sx,h*sy),CornerRadius(14*sx,14*sy),style=Stroke(2*sx))}
  block(18f,66f,142f,88f,LabPale); block(480f,66f,142f,88f,LabPale); block(245f,42f,150f,136f,Color(0xFFDDF1EA))
  line(160f,110f,245f,110f); line(395f,110f,480f,110f)
  when(module) {
   6 -> {line(245f,110f,294f,110f);line(294f,75f,294f,145f,w=7f);line(310f,75f,310f,145f,w=7f);line(310f,110f,395f,110f)}
   7 -> {line(245f,110f,270f,110f);for(i in 0..3)drawCircle(live,15*sx,p(285f+i*21,110f),style=Stroke(4*sx));line(351f,110f,395f,110f)}
   8,19 -> {line(280f,72f,280f,148f,w=6f);line(280f,92f,340f,60f);line(280f,128f,340f,160f);line(340f,60f,395f,60f);line(340f,160f,395f,160f)}
   9 -> {val a=p(270f,65f);val b=p(270f,155f);val c=p(370f,110f);val path=Path().apply{moveTo(a.x,a.y);lineTo(b.x,b.y);lineTo(c.x,c.y);close()};drawPath(path,LabWire,style=Stroke(4*sx));line(245f,88f,270f,88f);line(245f,132f,270f,132f);line(370f,110f,395f,110f)}
   13 -> {line(245f,110f,275f,110f);drawCircle(LabAmber,18*sx,p(320f,110f));drawCircle(live,18*sx,p(320f,110f),style=Stroke(4*sx));line(338f,110f,395f,110f)}
   23,24,25 -> {line(245f,90f,275f,90f);line(245f,130f,275f,130f);drawRoundRect(live,p(275f,70f),Size(90*sx,80*sy),CornerRadius(24*sx,24*sx),style=Stroke(5*sx));line(365f,110f,395f,110f)}
   else -> {line(245f,110f,270f,110f);val q=Path().apply{moveTo(p(270f,110f).x,p(270f,110f).y);for(i in 0..5){val y=if(i%2==0)78f else 142f;lineTo(p(280f+i*13f,y).x,p(280f+i*13f,y).y)};lineTo(p(350f,110f).x,p(350f,110f).y)};drawPath(q,live,style=Stroke(5*sx,cap=StrokeCap.Round));line(350f,110f,395f,110f)}
  }
  // Animated-looking signal bar changes immediately with the slider.
  line(18f,184f,622f,184f,LabWire.copy(alpha=0.18f),2f);line(18f,184f,18f+604f*level,184f,LabAmber,7f);drawCircle(LabAmber,8*sx,p(18f+604f*level,184f))
 }
}
