package ng.eazylife.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

private val lesson18 = NativeLessonContent(
    moduleLabel = "MODULE 18", title = "Embedded Systems Design and Real-Time Control", timeText = "About 60–70 minutes",
    learnHeading = "Design the behaviour before writing the code",
    learnIntro = "An embedded system combines hardware, firmware, power, mechanical interfaces and its operating environment. Reliable behaviour begins with measurable requirements.",
    concepts = listOf(
        LessonConcept("Requirements and architecture", listOf("A useful requirement states the input, expected behaviour, operating conditions, timing and how success will be verified.", "Separate functional requirements from constraints such as response time, reliability, power, environment, cost, maintainability and safety.", "A layered architecture separates hardware access, input processing, decision logic, output control, communication and diagnostics.")),
        LessonConcept("Finite-state machines", listOf("A finite-state machine (FSM) represents a controller using named states and explicit transitions. Typical states include STARTUP, IDLE, RUNNING, PAUSED and FAULT.", "Define what event or condition causes each transition. Define actuator outputs in every state, especially fault and startup states.", "A fault transition must place outputs in a defined safe condition. Resetting a software variable does not automatically remove a physical hazard.")),
        LessonConcept("Scheduling, deadlines and watchdogs", listOf("A real-time system is judged by whether required work completes within its deadline, not simply by average speed.", "Use non-blocking scheduling for periodic tasks. Keep interrupt service routines short and avoid long delays inside time-critical paths.", "Watchdogs can recover from stalled firmware, but they do not replace fault detection, safe hardware design or a deliberate recovery strategy."))
    ),
    callout = "For any actuator that can create a hazard, define a safe state independently of normal application logic. Software reset alone is not a safety system.",
    glossary = listOf(LessonTerm("FSM", "Finite-state machine: named states and defined transitions."), LessonTerm("Deadline", "The latest time by which a task must complete."), LessonTerm("Latency", "Time between an event and the system's response."), LessonTerm("Watchdog", "A timer that can reset a controller if firmware stops servicing it."), LessonTerm("Fail-safe state", "A defined condition intended to reduce risk when a fault occurs.")),
    experimentHeading = "Controller state-machine workbench", experimentIntro = "Trigger events and observe the controller move between startup, idle, running and fault states.",
    modelCaveat = "Conceptual state model. It does not simulate hardware timing, electrical interlocks, watchdog registers or functional safety certification.",
    experimentPrompts = listOf("What should happen to an actuator when a sensor becomes invalid?", "Why should state transitions be explicit?", "Why is a watchdog not a substitute for a safe hardware design?"),
    buildHeading = "Plan a small pump controller", buildIntro = "Write a state table before wiring an actuator.",
    components = listOf("Microcontroller development board", "Two low-voltage pushbuttons or simulated inputs", "Status LEDs with series resistors", "Low-voltage relay/driver module for a non-hazardous test load", "Current-limited supply"),
    safetyNote = "Start with LEDs as outputs. If an actuator is later added, use a rated driver, independent power path and suitable protection. Do not use this classroom exercise to control mains or safety-critical equipment.",
    wiring = listOf(LessonWire("Start input", "Digital input with a defined pull-up or pull-down"), LessonWire("Stop input", "Separate digital input with a defined idle state"), LessonWire("Run indicator", "LED plus series resistor on a suitable output"), LessonWire("Fault indicator", "Separate LED plus series resistor")),
    wiringNote = "Create a table for each state listing accepted inputs, output commands, timeout behaviour and recovery conditions before implementing code.",
    observations = listOf("Startup should initialise outputs to a known safe state.", "Invalid sensor data should lead to a defined fault response, not an assumed normal reading.", "A state table makes edge cases easier to review and test."),
    troubleshooting = listOf(LessonTrouble("Controller skips a state", "Check event conditions, transition priority and whether a blocking delay prevents the input being processed."), LessonTrouble("Output remains active after fault", "Define output defaults on every state transition and consider independent hardware disable."), LessonTrouble("Periodic task timing drifts", "Use a monotonic time base and schedule against deadlines rather than chaining variable-duration delays.")),
    quiz = LessonQuiz("Embedded design check", "Choose a sound real-time design principle.", "What should a controller do when a critical sensor becomes invalid?", listOf("Assume the last value is always correct", "Enter a defined fault response", "Disable all diagnostics"), 1, "Correct. Invalid critical data needs a defined fault response.", "Not quite. Define and test a fault response for invalid sensor data.")
)

private val lesson19 = NativeLessonContent(
    moduleLabel = "MODULE 19", title = "Digital Control, Motor Control and Feedback Systems", timeText = "About 60–70 minutes",
    learnHeading = "Measure the result and correct the error",
    learnIntro = "A motor is an electromagnetic load that needs a suitable driver. Feedback control compares measured behaviour with a target and adjusts the command.",
    concepts = listOf(
        LessonConcept("PWM and H-bridge control", listOf("PWM duty cycle is the fraction of each period spent in the active state. Higher duty often increases average motor drive, but speed is not a fixed linear function of duty.", "An H-bridge controls motor current direction. Never activate both switches in the same bridge leg: shoot-through can short the supply.", "Use a motor driver rated for supply voltage, running current and stall current. Include suitable decoupling and transient protection.")),
        LessonConcept("Encoders and speed measurement", listOf("An encoder produces pulses related to shaft movement. A single channel can estimate speed; quadrature A/B signals can also indicate direction.", "RPM = (pulses per second × 60) ÷ pulses per revolution. Confirm whether the encoder specification is pulses per channel, cycles or counts after quadrature decoding.", "Count pulses over a time window or measure pulse intervals. Low speed, missed edges and noisy wiring affect accuracy.")),
        LessonConcept("Open-loop, PI and PID control", listOf("Open-loop control applies a command without measuring the result. Closed-loop control compares setpoint and feedback to calculate error.", "A proportional term responds to present error. Integral action accumulates persistent error. Derivative action responds to the rate of change and can amplify measurement noise.", "Tune gradually, apply output limits and anti-windup, filter noisy feedback where appropriate and test changes in load. PID gains are not universal constants."))
    ),
    callout = "Never power a motor directly from a microcontroller GPIO pin. Check the driver's truth table and current limits; include a safe stop and account for motor stall current.",
    glossary = listOf(LessonTerm("Setpoint", "The desired value for a controlled quantity."), LessonTerm("Feedback", "A measured output returned to the controller."), LessonTerm("Error", "Setpoint minus measured value."), LessonTerm("Encoder", "A sensor that reports movement through pulses or position data."), LessonTerm("Anti-windup", "A method to prevent integral accumulation when the output is saturated.")),
    experimentHeading = "Closed-loop motor speed controller", experimentIntro = "Adjust target speed, measured speed and proportional gain to see how a simple controller changes its command.",
    modelCaveat = "Simplified proportional-control teaching model. It does not simulate motor electrical dynamics, inertia, load torque, sampling delay, encoder quantisation or full PID tuning.",
    experimentPrompts = listOf("What happens to error when measured speed equals the setpoint?", "Why can a proportional-only controller leave steady-state error under load?", "What can happen if integral action is too aggressive?"),
    buildHeading = "Measure a low-voltage motor with an encoder", buildIntro = "Use a small geared motor and a rated driver, then record encoder pulses at a known command.",
    components = listOf("Low-voltage DC gearmotor with encoder", "Motor driver rated above motor stall current", "Microcontroller with interrupt-capable input", "Separate motor supply within ratings", "Flyback/transient protection as required by driver", "Wheels secured or motor shaft safely guarded"),
    safetyNote = "Keep wheels and shafts clear. Do not stall a motor by hand. Use a current-limited supply and stop if the driver or motor overheats. Never reverse direction abruptly at high speed.",
    wiring = listOf(LessonWire("PWM and direction outputs", "Driver logic inputs according to its datasheet"), LessonWire("Motor terminals", "Driver motor outputs"), LessonWire("Encoder A/B", "Microcontroller inputs with appropriate pull-ups and voltage levels"), LessonWire("Ground reference", "Join logic and driver grounds only as specified by the driver design")),
    wiringNote = "Measure pulses over a known interval, calculate RPM using the encoder's actual counts-per-revolution definition, then compare measured speed with the target.",
    observations = listOf("A higher PWM duty usually increases speed until supply, load or motor limits dominate.", "Feedback can correct speed changes caused by load variation.", "Encoder resolution and sampling window affect measured speed stability."),
    troubleshooting = listOf(LessonTrouble("Motor does not move", "Check motor supply, driver enable, direction inputs, common reference and stall-current suitability."), LessonTrouble("RPM reading is doubled", "Check whether the code counts rising edges only or both edges and whether quadrature multiplication is included."), LessonTrouble("Speed oscillates", "Reduce gain, check sampling interval and encoder noise, then tune one control term at a time.")),
    quiz = LessonQuiz("Motor feedback check", "Recall the purpose of feedback.", "A closed-loop controller adjusts its output using:", listOf("Only a fixed delay", "The measured result compared with the target", "The motor colour"), 1, "Correct. Feedback compares the measured result with the setpoint.", "Not quite. Closed-loop control uses measured output to calculate error.")
)

private val lesson20 = NativeLessonContent(
    moduleLabel = "MODULE 20", title = "Robotics and Mechatronic Systems", timeText = "About 60–70 minutes",
    learnHeading = "Integrate mechanical, electrical and software systems",
    learnIntro = "A robot is a system: mechanical structure, power, sensors, actuators and embedded control must work together to achieve a task.",
    concepts = listOf(
        LessonConcept("Robot architecture and drive types", listOf("Differential drive uses two independently driven wheels. Changing their relative speeds creates forward, reverse and turning motion.", "Car-like steering, tracked drive and articulated mechanisms suit different tasks and bring different mechanical and control challenges.", "Choose a mechanism based on terrain, payload, speed, turning space, precision, energy, cost and maintainability.")),
        LessonConcept("Differential-drive kinematics", listOf("For left and right wheel linear speeds vL and vR, centre speed v = (vR + vL)/2.", "If wheel spacing is b, yaw rate ω = (vR − vL)/b. Equal wheel speeds produce straight motion; opposite wheel speeds produce an in-place turn in the ideal model.", "Real robots experience wheel slip, unequal wheel diameters, caster drag, backlash and uneven floors.")),
        LessonConcept("Integration and power distribution", listOf("Separate motor power paths from sensitive sensor and logic wiring. Use suitable regulators, fuses, connectors and decoupling.", "Check motor driver current, battery capability, mechanical fasteners, cable routing and enclosure access.", "Test subsystems independently before integration. Record a repeatable test procedure and inspect the robot after each run."))
    ),
    callout = "A robot that moves on a bench is not automatically safe on the floor. Guard moving parts, provide a reachable stop control and test at low speed in a clear area.",
    glossary = listOf(LessonTerm("Mechatronics", "Integration of mechanical, electronic and control engineering."), LessonTerm("Differential drive", "Mobile base steered by changing the relative speed of two driven wheels."), LessonTerm("Yaw rate", "Rate of rotation about the vertical axis."), LessonTerm("Actuator", "A device that converts a control command into physical action."), LessonTerm("Payload", "The useful load carried or manipulated by a robot.")),
    experimentHeading = "Differential-drive motion simulator", experimentIntro = "Set left and right wheel speeds and observe the ideal robot's forward speed and turning direction.",
    modelCaveat = "Ideal no-slip kinematics. It does not model acceleration, wheel slip, caster drag, motor dynamics or obstacles.",
    experimentPrompts = listOf("What happens when left and right wheel speeds are equal?", "What happens when the wheels turn at equal speed in opposite directions?", "Why does real wheel odometry drift over time?"),
    buildHeading = "Plan a small two-wheel rover", buildIntro = "Draw the mechanical, power and signal blocks before assembling the chassis.",
    components = listOf("Two-wheel differential-drive chassis and caster", "Two geared DC motors", "Rated dual H-bridge driver", "Microcontroller and motor supply", "Battery protection and accessible stop switch", "Optional wheel encoders and distance sensor"),
    safetyNote = "Secure the chassis, guard wheels/gears and keep fingers clear. Use a protected battery and driver sized for stall current. Test on the floor at low speed with a clear stop area.",
    wiring = listOf(LessonWire("Controller PWM/direction", "Driver logic inputs"), LessonWire("Driver outputs", "Left and right motors"), LessonWire("Battery", "Protected motor supply input within driver limits"), LessonWire("Sensors", "Controller inputs with compatible voltage levels")),
    wiringNote = "Test each motor independently with wheels raised, verify direction, then place the robot on the floor and test straight motion at low speed.",
    observations = listOf("Equal wheel speeds create straight-line motion in the ideal model.", "A speed difference creates a turn.", "Mechanical alignment and matched wheels improve repeatability."),
    troubleshooting = listOf(LessonTrouble("Robot veers on a straight command", "Check wheel diameter, motor mismatch, alignment, surface friction and PWM calibration."), LessonTrouble("Controller resets when motors start", "Review battery capability, power separation, grounding and decoupling."), LessonTrouble("Robot turns opposite to expectation", "Check motor polarity, direction logic and the sign convention used in the model.")),
    quiz = LessonQuiz("Robotics systems check", "Apply differential-drive behaviour.", "If both wheels rotate forward at the same speed, the ideal robot:", listOf("Moves straight", "Rotates in place", "Moves sideways"), 0, "Correct. Equal forward wheel speeds produce straight motion.", "Not quite. Equal forward wheel speeds produce straight motion in the ideal model.")
)

private val lesson21 = NativeLessonContent(
    moduleLabel = "MODULE 21", title = "Robotics Sensors, Navigation and Autonomy", timeText = "About 60–75 minutes",
    learnHeading = "Sense, estimate, plan, act and check again",
    learnIntro = "An autonomous robot repeatedly measures its environment and internal state, estimates where it is, selects an action and observes the result.",
    concepts = listOf(
        LessonConcept("Sensor selection and limitations", listOf("Ultrasonic sensors estimate distance from acoustic echo time, but soft, angled or narrow objects can return weak echoes and nearby targets may be inside minimum range.", "Time-of-flight sensors use reflected light; sunlight, target reflectivity and field of view affect performance. Encoders estimate wheel motion; IMUs measure angular rate and specific force.", "Cameras, lidar and GNSS provide different kinds of information. Select sensors by range, field of view, update rate, latency, noise, environment, power and cost.")),
        LessonConcept("Sensor fusion and localisation", listOf("Sensor fusion combines evidence from multiple sources. A simple weighted average is a teaching starting point, not a complete estimator.", "Wheel odometry accumulates error from slip and wheel mismatch. Gyroscopes drift when integrated; accelerometers are affected by gravity and vibration.", "A robot can combine encoders, IMU, range sensors, camera or GNSS to improve its estimate. Timestamp alignment and uncertainty matter.")),
        LessonConcept("Navigation and autonomy", listOf("Reactive behaviour responds directly to current measurements, such as stopping for a nearby obstacle.", "Deliberative planning uses goals and a map or representation to choose a route. Hybrid systems combine a planner with fast protective behaviour.", "Define what happens when sensors disagree, localisation confidence falls, communication stops or the robot cannot find a safe path."))
    ),
    callout = "Obstacle avoidance is not a certified collision-prevention system. Test in a controlled clear area, keep speeds low and provide a manual stop.",
    glossary = listOf(LessonTerm("Localisation", "Estimating the robot's position and orientation."), LessonTerm("Odometry", "Estimating motion by integrating wheel or other motion measurements."), LessonTerm("Sensor fusion", "Combining measurements from multiple sources."), LessonTerm("Field of view", "The angular region a sensor can observe."), LessonTerm("Path planning", "Choosing a route from a start state to a goal while respecting constraints.")),
    experimentHeading = "Sensor fusion and obstacle response", experimentIntro = "Combine two distance readings with adjustable weights and choose a simple robot response threshold.",
    modelCaveat = "Illustrative weighted average and threshold logic. Weights are not calibrated accuracy values and the model does not implement SLAM or a full navigation planner.",
    experimentPrompts = listOf("Why should two sensor readings be time-aligned before fusion?", "What happens when one sensor is unreliable?", "Why should obstacle response remain active even when a route planner is running?"),
    buildHeading = "Create a basic obstacle-aware rover test", buildIntro = "Begin with a reactive stop/turn behaviour and log sensor values before attempting mapping.",
    components = listOf("Differential-drive rover and rated motor driver", "Ultrasonic or time-of-flight distance sensor", "Wheel encoders if available", "Microcontroller and protected battery", "Accessible stop switch and status indicator"),
    safetyNote = "Test at low speed in a clear, bounded area. Do not use an educational robot around people, stairs or traffic. Provide a manual stop and verify sensor blind spots.",
    wiring = listOf(LessonWire("Range sensor", "Controller interface using compatible voltage levels"), LessonWire("Motor driver", "Controller PWM/direction signals"), LessonWire("Encoders", "Interrupt-capable inputs with correct pull-ups"), LessonWire("Power", "Protected battery to driver and regulated logic supply")),
    wiringNote = "Log raw range values, timeout conditions and motor commands. Test soft, angled and narrow targets at several distances to understand sensor limits.",
    observations = listOf("Range sensors have minimum and maximum useful distances.", "Sensor fusion can reduce dependence on one measurement but can also combine bad data.", "A safe local stop response should not depend entirely on remote connectivity."),
    troubleshooting = listOf(LessonTrouble("Robot stops for no visible obstacle", "Check sensor field of view, crosstalk, timeout handling and threshold hysteresis."), LessonTrouble("Robot misses an obstacle", "Check minimum range, target angle/material, mounting and update rate."), LessonTrouble("Position estimate drifts", "Check wheel calibration, slip, sensor timing and fusion assumptions.")),
    quiz = LessonQuiz("Autonomy check", "Choose a robust behaviour principle.", "Why combine a route planner with a local obstacle response?", listOf("To remove the need for sensors", "To respond quickly to unexpected obstacles", "To guarantee collision-free operation"), 1, "Correct. Local reactive behaviour can respond quickly to unexpected obstacles.", "Not quite. Local obstacle response helps react quickly to unexpected conditions.")
)

private val lesson22 = NativeLessonContent(
    moduleLabel = "MODULE 22", title = "Wireless Communication and IoT Systems", timeText = "About 60–75 minutes",
    learnHeading = "Connect physical devices without losing reliability",
    learnIntro = "An IoT system connects sensors, embedded devices, gateways, networks and applications. Connectivity is useful only when data, security and failure behaviour are designed well.",
    concepts = listOf(
        LessonConcept("Choose a wireless technology", listOf("Wi-Fi supports IP networking and higher data rates but often uses more energy. Bluetooth Low Energy supports nearby, low-power data exchange.", "Zigbee and Thread support low-power networks. LoRaWAN supports long-range, low-data-rate telemetry. Cellular provides wide-area coverage with energy and service-cost trade-offs.", "Choose by range, data rate, power, latency, infrastructure, region, cost and antenna/environment conditions.")),
        LessonConcept("Network and messaging basics", listOf("An access point provides Wi-Fi access; DHCP commonly assigns IP addresses; DNS maps names to addresses; routers forward traffic between networks.", "HTTP uses request/response patterns. MQTT uses publish/subscribe messaging through a broker and is useful for lightweight telemetry.", "Define message units, timestamps, device identity, retained/stale-data behaviour, reconnect strategy and command acknowledgement.")),
        LessonConcept("Security and offline behaviour", listOf("Use unique credentials, authenticated connections, encrypted transport where supported, least privilege and controlled firmware updates.", "Do not expose device control endpoints publicly without authentication and appropriate network security.", "Plan what happens when Wi-Fi or the cloud is unavailable. Keep local safety functions local and mark stale readings clearly."))
    ),
    callout = "Do not place passwords, private keys or long-lived credentials in public source code. A remote connection must never be the only protection for a physical actuator.",
    glossary = listOf(LessonTerm("Gateway", "A device that connects local nodes to another network or service."), LessonTerm("MQTT", "Lightweight publish/subscribe messaging protocol."), LessonTerm("Broker", "A service that routes published messages to subscribers."), LessonTerm("Telemetry", "Measurements and status data sent by a device."), LessonTerm("Stale data", "A value that has not been refreshed within its expected time window.")),
    experimentHeading = "IoT telemetry and connection-state trainer", experimentIntro = "Change connectivity and message age to see when a dashboard should report live, delayed or offline data.",
    modelCaveat = "Conceptual state model. It does not connect to a network or implement cryptography, MQTT, HTTP or radio timing.",
    experimentPrompts = listOf("Why should a dashboard display a timestamp?", "What should a local controller do if cloud connectivity is lost?", "Why must device credentials not be committed to a public repository?"),
    buildHeading = "Create a local sensor dashboard", buildIntro = "Use a development board and a local network. Keep control local and begin with read-only telemetry.",
    components = listOf("ESP32 or compatible Wi-Fi microcontroller", "Documented low-voltage sensor module", "USB power supply", "Local Wi-Fi access point", "Phone or computer browser on the same network"),
    safetyNote = "Use a trusted local network and unique credentials. Do not expose an unauthenticated actuator control endpoint to the internet. Keep outputs in a safe state when communication fails.",
    wiring = listOf(LessonWire("Sensor power and signal", "ESP32-compatible pins and voltage levels"), LessonWire("ESP32", "Local Wi-Fi network"), LessonWire("Dashboard client", "Browser on the same local network")),
    wiringNote = "Display sensor value, unit, device status and last-update time. Simulate disconnection and confirm that stale values are clearly marked rather than presented as live.",
    observations = listOf("A local dashboard can work without publishing the device to the public internet.", "MQTT clients publish to topics and subscribers receive messages through a broker.", "A device should reconnect safely and report missing or stale data."),
    troubleshooting = listOf(LessonTrouble("Device does not join Wi-Fi", "Check SSID, credentials, signal strength, band compatibility and network settings."), LessonTrouble("Dashboard shows stale values", "Check publish interval, timestamps, topic names and reconnect logic."), LessonTrouble("Device reconnects but misses commands", "Use acknowledgements, retained-state rules carefully and define command expiry and authentication.")),
    quiz = LessonQuiz("IoT systems check", "Choose the right offline behaviour.", "If a remote IoT connection is lost, a local safety function should:", listOf("Stop existing safety checks", "Continue operating locally within its safe design", "Wait indefinitely for the cloud"), 1, "Correct. Local safety behaviour must not depend on cloud connectivity.", "Not quite. Local safety functions should continue independently of remote connectivity.")
)

private val lesson23 = NativeLessonContent(
    moduleLabel = "MODULE 23", title = "Integrated Circuits and Logic Gates", timeText = "About 50–60 minutes",
    learnHeading = "Build digital decisions from logic functions",
    learnIntro = "A logic IC contains semiconductor circuits that process digital states. Gates implement Boolean operations and are combined to create larger functions.",
    concepts = listOf(
        LessonConcept("IC packages and pinouts", listOf("An IC package protects a silicon die and connects its internal circuitry to pins. Identify the exact part number and consult its datasheet before wiring.", "For many 14-pin 74HC logic ICs, pin 14 is VCC and pin 7 is GND, but always verify the specific device.", "Place a 100 nF ceramic bypass capacitor close between supply and ground. Tie unused CMOS inputs to a defined logic level.")),
        LessonConcept("Logic levels and truth tables", listOf("A digital input recognises voltage ranges as LOW and HIGH. Noise margins separate guaranteed ranges from the uncertain transition region.", "AND is HIGH only when both inputs are HIGH. OR is HIGH when at least one input is HIGH. NOT inverts its input.", "NAND and NOR are inverted AND/OR functions. XOR is HIGH when inputs differ; XNOR is HIGH when inputs match.")),
        LessonConcept("Practical logic ICs", listOf("A 74HC08 contains four two-input AND gates. Other families provide OR, NAND, NOR, XOR and inverter functions.", "Check supply voltage, input thresholds, output drive, propagation delay and pinout. HC and HCT families can have different input-level compatibility.", "Use pull-up or pull-down resistors for switches. Never leave CMOS inputs floating and do not exceed output-current ratings."))
    ),
    callout = "Do not assume similar-looking ICs have the same pinout or voltage limits. Use the exact manufacturer's datasheet and a 100 nF bypass capacitor near the supply pins.",
    glossary = listOf(LessonTerm("Boolean algebra", "Mathematics of binary logical variables."), LessonTerm("Truth table", "A table listing output states for every input combination."), LessonTerm("Noise margin", "The guaranteed separation between valid LOW/HIGH output and input levels."), LessonTerm("Propagation delay", "Time between an input transition and corresponding output transition."), LessonTerm("Floating input", "An input without a defined logic level.")),
    experimentHeading = "Logic gate truth-table workbench", experimentIntro = "Select a gate and toggle its inputs to inspect the output state.",
    modelCaveat = "Ideal Boolean model. It does not model voltage thresholds, propagation delay, output drive, noise or metastability.",
    experimentPrompts = listOf("For an AND gate, when is the output HIGH?", "How does NAND differ from AND?", "Why should unused CMOS inputs not be left floating?"),
    buildHeading = "Build a 74HC08 AND gate indicator", buildIntro = "Use one gate from a documented 74HC08 IC and two defined digital inputs.",
    components = listOf("74HC08 quad two-input AND IC", "100 nF ceramic bypass capacitor", "Two pushbuttons and 10 kΩ pull-down resistors", "LED and suitable series resistor", "5 V regulated supply if supported by the exact part"),
    safetyNote = "Confirm the exact IC supply range and pinout. Disconnect power before changing wiring. Keep all input voltages within the IC's specified limits.",
    wiring = listOf(LessonWire("IC VCC and GND", "Pins per exact datasheet; commonly 14 and 7 on 14-pin 74HC08"), LessonWire("Bypass capacitor", "100 nF close between VCC and GND"), LessonWire("Two switch inputs", "Two AND gate inputs, each held LOW by a pull-down and driven HIGH by its switch"), LessonWire("Gate output", "LED through a series resistor to GND, within output-current limits")),
    wiringNote = "Test all four input combinations and compare the LED state with the AND truth table. Keep unused gate inputs at a defined logic level.",
    observations = listOf("AND output is HIGH only for input combination 1,1.", "NAND output is the inverse of AND.", "A floating input can cause unpredictable behaviour and extra current."),
    troubleshooting = listOf(LessonTrouble("Output flickers with switch", "Add suitable input bias and debounce; check wiring and switch contacts."), LessonTrouble("IC behaves unpredictably", "Check supply bypass, unused inputs, ground and pin numbering."), LessonTrouble("LED does not light", "Check gate output state, LED polarity, series resistor and IC pinout.")),
    quiz = LessonQuiz("Logic gates check", "Apply the AND truth table.", "For an AND gate, output is HIGH when:", listOf("Either input is HIGH", "Both inputs are HIGH", "Both inputs are LOW"), 1, "Correct. AND requires both inputs HIGH.", "Not quite. AND output is HIGH only when both inputs are HIGH.")
)

@Composable
fun NativeLaterLessonBScreen(padding: PaddingValues, lessonNumber: Int, onBack: () -> Unit) {
    val content = when (lessonNumber) {
        18 -> lesson18; 19 -> lesson19; 20 -> lesson20; 21 -> lesson21; 22 -> lesson22; 23 -> lesson23
        else -> return
    }
    NativeLessonScreen(padding, content, onBack, experiment = { LaterLessonBPractice(lessonNumber) })
}

@Composable
private fun ColumnScope.LaterLessonBPractice(number: Int) {
    when (number) {
        18 -> StateMachinePractice()
        19 -> MotorControlPractice()
        20 -> RoverPractice()
        21 -> FusionPractice()
        22 -> IotPractice()
        23 -> LogicPractice()
    }
}
@Composable
private fun BSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, suffix: String, onChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Brand.ink, fontSize = 12.sp)
            Text("${"%.1f".format(value)}$suffix", color = Brand.teal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}
@Composable
private fun BResult(label: String, value: String) {
    Row(Modifier.fillMaxWidth().background(Brand.pale, RoundedCornerShape(9.dp)).padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Brand.muted, fontSize = 12.sp)
        Text(value, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}
@Composable
private fun StateMachinePractice() {
    var state by remember { mutableStateOf("IDLE") }
    var sensorOk by remember { mutableStateOf(true) }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { FilterChip(selected = sensorOk, onClick = { sensorOk = true; if(state=="FAULT") state="IDLE" }, label = { Text("Sensor OK") }); FilterChip(selected = !sensorOk, onClick = { sensorOk = false; state="FAULT" }, label = { Text("Sensor fault") }) }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { FilterChip(selected = state=="IDLE", onClick = { if(sensorOk) state="IDLE" }, label = { Text("Idle") }); FilterChip(selected = state=="RUNNING", onClick = { if(sensorOk) state="RUNNING" }, label = { Text("Run") }); FilterChip(selected = state=="FAULT", onClick = { state="FAULT" }, label = { Text("Fault") }) }
    BResult("Current state", state); BResult("Actuator command", if(state=="RUNNING" && sensorOk) "ON" else "OFF")
    Text(if(state=="FAULT") "Fault state forces the output OFF. Restore the sensor condition and deliberately reset." else "A real design should define entry, exit, timeout and recovery rules for every state.", color = Brand.muted, fontSize = 12.sp)
}
@Composable
private fun MotorControlPractice() {
    var target by remember { mutableStateOf(1500f) }; var measured by remember { mutableStateOf(900f) }; var gain by remember { mutableStateOf(0.04f) }
    BSlider("Target speed", target, 0f..3000f, " RPM") { target = it }; BSlider("Measured speed", measured, 0f..3000f, " RPM") { measured = it }; BSlider("Proportional gain", gain, 0.005f..0.1f, "") { gain = it }
    val error=target-measured; val command=(50f+gain*error).coerceIn(0f,100f)
    BResult("Speed error", "${error.roundToInt()} RPM"); BResult("Illustrative PWM command", "${command.roundToInt()}%")
    LinearProgressIndicator(progress = { command/100f }, modifier = Modifier.fillMaxWidth(), color = ToolTeal)
    Text("Simplified P controller. A real controller needs calibration, output limits, safe direction changes and measured feedback.", color = Brand.muted, fontSize = 12.sp)
}
@Composable
private fun RoverPractice() {
    var left by remember { mutableStateOf(100f) }; var right by remember { mutableStateOf(100f) }; var spacing by remember { mutableStateOf(0.16f) }
    BSlider("Left wheel speed", left, -300f..300f, " cm/s") { left=it }; BSlider("Right wheel speed", right, -300f..300f, " cm/s") { right=it }; BSlider("Wheel spacing", spacing, 0.1f..0.4f, " m") { spacing=it }
    val v=(left+right)/2f; val omega=(right-left)/(spacing*100f)
    BResult("Centre speed", "${"%.1f".format(v)} cm/s"); BResult("Yaw rate", "${"%.2f".format(omega)} rad/s")
    Text(if(abs(left-right)<1f) "Equal wheel speeds: straight motion." else if(left*right<0) "Opposite wheel directions: turning around a near-zero centre speed." else "Different wheel speeds: curved motion.", color = Brand.muted, fontSize = 12.sp)
}
@Composable
private fun FusionPractice() {
    var a by remember { mutableStateOf(42f) }; var wa by remember { mutableStateOf(3f) }; var b by remember { mutableStateOf(48f) }; var wb by remember { mutableStateOf(1f) }
    BSlider("Sensor A range", a, 5f..150f, " cm") { a=it }; BSlider("Sensor A weight", wa, 1f..5f, "") { wa=it }; BSlider("Sensor B range", b, 5f..150f, " cm") { b=it }; BSlider("Sensor B weight", wb, 1f..5f, "") { wb=it }
    val estimate=(a*wa+b*wb)/(wa+wb)
    BResult("Weighted estimate", "${"%.1f".format(estimate)} cm"); BResult("Sensor disagreement", "${"%.1f".format(abs(a-b))} cm")
    Text("Weights are illustrative, not calibrated confidence values. Reject stale, invalid or badly time-aligned measurements before fusion.", color = Brand.muted, fontSize = 12.sp)
}
@Composable
private fun IotPractice() {
    var connected by remember { mutableStateOf(true) }; var age by remember { mutableStateOf(2f) }; var limit by remember { mutableStateOf(10f) }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { FilterChip(selected = connected, onClick = { connected=true }, label = { Text("Connected") }); FilterChip(selected = !connected, onClick = { connected=false }, label = { Text("Offline") }) }
    BSlider("Last message age", age, 0f..60f, " s") { age=it }; BSlider("Stale threshold", limit, 2f..30f, " s") { limit=it }
    val status=if(!connected) "OFFLINE" else if(age>limit) "STALE" else "LIVE"
    BResult("Dashboard state", status)
    Text("Always show the last-update time. Do not present stale data as current, and keep local safety behaviour independent of cloud connectivity.", color = Brand.muted, fontSize = 12.sp)
}
@Composable
private fun LogicPractice() {
    var gate by remember { mutableStateOf("AND") }; var a by remember { mutableStateOf(false) }; var b by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { listOf("AND","OR","NAND","XOR").forEach { FilterChip(selected=gate==it,onClick={gate=it},label={Text(it)}) } }
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { FilterChip(selected=a,onClick={a=!a},label={Text("A: ${if(a) 1 else 0}")}); FilterChip(selected=b,onClick={b=!b},label={Text("B: ${if(b) 1 else 0}")}) }
    val out=when(gate) { "AND" -> a&&b; "OR" -> a||b; "NAND" -> !(a&&b); else -> a.xor(b) }
    BResult("Output Y", if(out) "HIGH (1)" else "LOW (0)")
    Text("Toggle the inputs and compare all four combinations with the truth table.", color = Brand.muted, fontSize = 12.sp)
}
