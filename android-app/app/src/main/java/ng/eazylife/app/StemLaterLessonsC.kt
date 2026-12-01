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
import androidx.compose.material3.TextButton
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
import kotlin.math.pow
import kotlin.math.roundToInt

private val lesson24 = NativeLessonContent(
    moduleLabel = "MODULE 24", title = "Combinational Logic Design", timeText = "About 55–65 minutes",
    learnHeading = "Combine simple gates into useful logic functions",
    learnIntro = "A combinational circuit produces outputs from the present input values. It has no intended memory of earlier input states.",
    concepts = listOf(
        LessonConcept("Boolean expressions and truth tables", listOf("Represent each input and output as a binary variable. A truth table lists the output for every possible input combination.", "Use AND, OR and NOT to build expressions. NAND and NOR are universal gates because either type can be combined to implement any Boolean function.", "For n independent binary inputs, a complete truth table has 2^n rows.")),
        LessonConcept("Simplification and De Morgan's laws", listOf("Boolean algebra can simplify expressions while preserving their truth table. Fewer gates can reduce cost, delay and wiring complexity.", "De Morgan's laws: NOT(A AND B) = (NOT A) OR (NOT B); NOT(A OR B) = (NOT A) AND (NOT B).", "Karnaugh maps help group adjacent minterms to find simpler expressions for small numbers of variables.")),
        LessonConcept("Multiplexers, decoders and adders", listOf("A multiplexer selects one of several data inputs using select lines. A decoder activates an output associated with a binary input code.", "A half-adder adds two bits and produces sum A XOR B and carry A AND B.", "A full-adder includes a carry-in and can be cascaded to add multi-bit binary numbers."))
    ),
    callout = "The truth table must cover every input combination. Check active-HIGH/active-LOW conventions and the exact IC pinout before building a physical circuit.",
    glossary = listOf(LessonTerm("Minterm", "A product term that is HIGH for one input combination."), LessonTerm("Karnaugh map", "A visual method for simplifying Boolean expressions."), LessonTerm("Multiplexer", "A circuit that selects one of several inputs."), LessonTerm("Decoder", "A circuit that activates an output based on an input code."), LessonTerm("Half-adder", "A two-input combinational circuit producing sum and carry.")),
    experimentHeading = "Combinational logic designer", experimentIntro = "Select a function and toggle its inputs to inspect the output and truth-table behaviour.",
    modelCaveat = "Ideal Boolean logic. Real gates have propagation delay, input thresholds, output loading and possible hazards during transitions.",
    experimentPrompts = listOf("How many rows are in a truth table with three inputs?", "Why can NAND gates implement any Boolean function?", "What is the difference between a half-adder sum and carry?"),
    buildHeading = "Build a half-adder from logic gates", buildIntro = "Use one XOR gate and one AND gate to add two single binary digits.",
    components = listOf("74HC86 XOR gate IC", "74HC08 AND gate IC", "100 nF bypass capacitor for each IC", "Two input switches with defined pull-up/down resistors", "Two LEDs with series resistors", "Compatible regulated logic supply"),
    safetyNote = "Confirm IC voltage range and pinout. Tie unused inputs to defined logic levels and disconnect power before changing connections.",
    wiring = listOf(LessonWire("Input A and B", "Feed both the XOR and AND gate inputs"), LessonWire("XOR output", "Sum indicator LED through a series resistor"), LessonWire("AND output", "Carry indicator LED through a series resistor"), LessonWire("IC supplies", "Connect per datasheet and place 100 nF bypass capacitors close to each IC")),
    wiringNote = "Test A,B = 00, 01, 10 and 11. The sum is 1 for 01 and 10; carry is 1 only for 11.",
    observations = listOf("Half-adder outputs are Sum = A XOR B and Carry = A AND B.", "Both outputs are LOW when both inputs are LOW.", "When both inputs are HIGH, sum returns LOW and carry becomes HIGH."),
    troubleshooting = listOf(LessonTrouble("Output does not match truth table", "Check input pull resistors, IC pinout, gate type and supply bypass."), LessonTrouble("Inputs behave randomly", "Ensure no CMOS input is floating and the switches create defined logic levels."), LessonTrouble("LED outputs are dim or absent", "Check series resistor, LED polarity and gate output loading.")),
    quiz = LessonQuiz("Combinational logic check", "Recall the half-adder carry function.", "A half-adder carry output is HIGH when:", listOf("A and B are both HIGH", "A and B are different", "A is LOW regardless of B"), 0, "Correct. Carry = A AND B.", "Not quite. The carry output is A AND B.")
)

private val lesson25 = NativeLessonContent(
    moduleLabel = "MODULE 25", title = "Sequential Logic, Flip-Flops and Digital Memory", timeText = "About 60–70 minutes",
    learnHeading = "Store a bit and update it at the right time",
    learnIntro = "Unlike combinational logic, a sequential circuit depends on present inputs and stored state from an earlier moment.",
    concepts = listOf(
        LessonConcept("Latches and flip-flops", listOf("A latch is level-sensitive: it can accept input changes while enabled and hold its state when disabled.", "A flip-flop is edge-triggered. A positive-edge-triggered device samples its input at the rising clock edge and holds the result between edges.", "An active-HIGH NOR SR latch sets when S=1, resets when R=1, holds when both are 0 and has a forbidden S=R=1 condition. NAND versions use active-LOW inputs.")),
        LessonConcept("D, JK, T and SR devices", listOf("A D flip-flop transfers D to Q at the active clock edge. It is widely used in registers and pipelines.", "A JK flip-flop holds for J=K=0, resets for 0,1, sets for 1,0 and toggles for 1,1. A T flip-flop toggles when T=1 and holds when T=0.", "Some ICs provide asynchronous preset and clear inputs that can change state without waiting for a clock edge. Check active polarity and timing in the datasheet.")),
        LessonConcept("Timing and counters", listOf("Setup time is the interval data must be stable before the active edge; hold time is the interval it must remain stable after the edge.", "Propagation delay is the time from clock edge to output change. Violating timing can cause metastability.", "Cascaded flip-flops form counters and shift registers. A T flip-flop toggling on every rising edge divides the clock frequency by two."))
    ),
    callout = "This is a digital logic lesson, not a safety controller. Real circuits need correct clock conditioning, setup/hold timing, reset design and device-specific electrical limits.",
    glossary = listOf(LessonTerm("Latch", "Level-sensitive storage element."), LessonTerm("Flip-flop", "Edge-triggered one-bit storage element."), LessonTerm("Setup time", "Minimum data-stability time before a clock edge."), LessonTerm("Hold time", "Minimum data-stability time after a clock edge."), LessonTerm("Metastability", "A temporary uncertain state caused by timing violations.")),
    experimentHeading = "Flip-flop state bench", experimentIntro = "Select a storage type, change its inputs and apply a rising clock edge to update the stored state.",
    modelCaveat = "Ideal logical state model. It does not simulate setup/hold violations, propagation delay, metastability or a specific manufacturer's IC.",
    experimentPrompts = listOf("What happens to a D flip-flop output when D changes without a clock edge?", "How does a T flip-flop behave when T=1?", "Why are setup and hold times important?"),
    buildHeading = "Build a two-bit clocked counter", buildIntro = "Use a clock source and flip-flops with a documented reset and clock input.",
    components = listOf("Two D or T flip-flops with known pinout", "Clock source or debounced pushbutton clock", "Reset switch with defined polarity", "Two LEDs with series resistors", "100 nF bypass capacitor near each IC", "Compatible regulated supply"),
    safetyNote = "Use a clean, debounced clock. Confirm asynchronous reset/preset polarity and avoid floating inputs. Disconnect power before wiring changes.",
    wiring = listOf(LessonWire("Clock source", "Clock input of both flip-flops"), LessonWire("First stage", "Toggle or D logic configured to divide the clock by two"), LessonWire("Second stage", "Clocked from the first stage according to the selected counter design"), LessonWire("Q outputs", "LED indicators through current-limiting resistors")),
    wiringNote = "Observe the output sequence and compare it with a two-bit binary count. For a synchronous design, all flip-flops share the clock and combinational logic determines next state.",
    observations = listOf("A two-bit counter cycles through four binary states.", "A T flip-flop toggles when T is HIGH at its active clock edge.", "A pushbutton can generate multiple edges unless it is debounced."),
    troubleshooting = listOf(LessonTrouble("Counter skips states", "Check clock bounce, reset polarity and setup/hold timing."), LessonTrouble("Outputs change at unexpected times", "Check whether the IC is positive-edge or negative-edge triggered and inspect clock wiring."), LessonTrouble("IC overheats or behaves randomly", "Check supply polarity, bypass capacitor and floating inputs.")),
    quiz = LessonQuiz("Sequential logic check", "Recall the behaviour of a D flip-flop.", "A positive-edge D flip-flop samples its D input:", listOf("Continuously while clock is LOW", "At the active rising clock edge", "Only when power is removed"), 1, "Correct. It samples D at the active rising edge.", "Not quite. The D input is sampled at the active clock edge.")
)

private val lesson26 = NativeLessonContent(
    moduleLabel = "MODULE 26", title = "Digital Displays and Human Interfaces", timeText = "About 55–65 minutes",
    learnHeading = "Make a machine's state clear to its user",
    learnIntro = "A human-machine interface accepts commands and presents feedback. Good interfaces show what the system is doing, what input is expected and whether an action succeeded.",
    concepts = listOf(
        LessonConcept("Seven-segment displays", listOf("A seven-segment display uses LED bars labelled a to g to form digits. Each segment needs current limiting unless the module includes suitable drivers.", "Common-cathode displays share cathodes at ground and light a segment when its anode is driven HIGH. Common-anode displays share positive anodes and light a segment when its cathode is pulled LOW.", "Identify the exact pinout and common connection from the datasheet. Segment bit order and active logic differ between drivers.")),
        LessonConcept("Multiplexing and display drivers", listOf("A multi-digit display can share segment lines and enable one digit at a time. Rapid scanning makes the display appear continuous.", "Turn the previous digit off before changing segment data, then enable the next digit to reduce ghosting.", "Driver ICs such as 74HC4511, 74HC595 or dedicated display modules reduce controller workload, but current limits and wiring still matter.")),
        LessonConcept("Keypads, LCD and OLED", listOf("A matrix keypad arranges switches in rows and columns. The controller scans rows and columns to identify a pressed key.", "Character LCDs and OLEDs use different interfaces and voltage requirements. I²C backpacks reduce wiring but have address and logic-level considerations.", "Debounce keys, validate entered values and provide clear confirmation, error and recovery messages."))
    ),
    callout = "Do not connect a bare display directly to GPIO without current limiting. Use transistor stages or a driver IC when display current exceeds controller limits.",
    glossary = listOf(LessonTerm("Multiplexing", "Rapidly selecting one display digit or row at a time."), LessonTerm("Common cathode", "Display arrangement with shared LED cathodes."), LessonTerm("Common anode", "Display arrangement with shared LED anodes."), LessonTerm("Debouncing", "Suppressing repeated transitions from a mechanical switch."), LessonTerm("HMI", "Human-machine interface.")),
    experimentHeading = "Seven-segment display and keypad trainer", experimentIntro = "Choose a decimal digit and display type, then inspect the segment pattern and logic convention.",
    modelCaveat = "Logical display model. It does not simulate LED current, multiplex refresh flicker, driver propagation delay or physical pin mapping.",
    experimentPrompts = listOf("Which segments are lit to display digit 8?", "What is the main reason for multiplexing multi-digit displays?", "Why does a keypad need debouncing?"),
    buildHeading = "Build a one-digit seven-segment display", buildIntro = "Use a documented common-cathode or common-anode display and current-limiting resistors.",
    components = listOf("Single-digit seven-segment display with datasheet", "Seven current-limiting resistors selected for the display", "Arduino-compatible board or logic source", "Breadboard and jumper wires", "Optional 74HC4511 driver for compatible common-cathode display"),
    safetyNote = "Check display type, pinout and segment current. Do not drive a bare LED segment without a suitable resistor or driver.",
    wiring = listOf(LessonWire("Display common", "Connect according to common-cathode or common-anode type"), LessonWire("Segments a–g", "Each segment through its own current-limiting resistor and suitable logic/driver output"), LessonWire("Driver supply", "Within exact IC and display ratings; add local bypass capacitor")),
    wiringNote = "Display digits 0–9 and compare the lit segments with the truth table. Confirm whether the software/library expects active-HIGH or active-LOW segment bits.",
    observations = listOf("Digit 8 lights all seven segments.", "Common-cathode and common-anode displays use opposite segment drive conventions.", "Multiplexing reduces pin count but requires a refresh schedule."),
    troubleshooting = listOf(LessonTrouble("Segments show the wrong digit", "Check segment pin mapping, bit order and active logic."), LessonTrouble("Display is dim", "Check resistor values, driver current and multiplex duty cycle."), LessonTrouble("Ghosting between digits", "Disable the previous digit before updating segment data and enabling the next digit.")),
    quiz = LessonQuiz("Display interface check", "Recall the seven-segment pattern.", "Which decimal digit normally lights all seven main segments?", listOf("1", "4", "8"), 2, "Correct. Digit 8 lights segments a through g.", "Not quite. Digit 8 uses all seven main segments.")
)

private val lesson27 = NativeLessonContent(
    moduleLabel = "MODULE 27", title = "DAC and Signal Generation", timeText = "About 55–65 minutes",
    learnHeading = "Convert digital numbers into analogue levels",
    learnIntro = "A digital-to-analogue converter maps a digital code to a corresponding analogue voltage or current. Its output has a finite set of levels.",
    concepts = listOf(
        LessonConcept("Resolution and quantisation", listOf("An N-bit DAC has 2^N possible input codes. An ideal unipolar LSB step is approximately Vref/2^N.", "For a common ideal transfer, Vout = code × Vref/2^N. The highest code is one LSB below Vref.", "Real accuracy also depends on reference quality, offset, gain error, linearity, noise, output loading and the device's transfer-function definition.")),
        LessonConcept("R-2R resistor ladders", listOf("An R-2R ladder uses two resistor values in a repeated network to create binary-weighted contributions.", "Each digital input switches a branch to a defined logic voltage or ground. The contributions combine into an output proportional to the digital code.", "Resistor ratio matching, termination, switch resistance and output loading affect accuracy. Buffer the output before driving a load.")),
        LessonConcept("PWM and waveform generation", listOf("PWM is a digital switching output. A low-pass RC filter can smooth its average level, but ripple remains and response becomes slower as filtering increases.", "A sampled DAC waveform can approximate a sine, triangle or other signal. Sample rate and reconstruction filtering determine output quality.", "Many microcontrollers have ADC inputs but not a true DAC output. Check the exact board capabilities."))
    ),
    callout = "PWM is not automatically a true DAC. Keep analogue outputs within the receiving circuit's input range and use a buffer where the output load requires it.",
    glossary = listOf(LessonTerm("DAC", "Digital-to-analogue converter."), LessonTerm("LSB", "Least significant bit; the smallest code step."), LessonTerm("Quantisation", "Mapping continuous values to discrete output codes."), LessonTerm("R-2R ladder", "A resistor network that generates binary-weighted analogue levels."), LessonTerm("Reconstruction filter", "A low-pass filter used to smooth sampled output transitions.")),
    experimentHeading = "DAC resolution and waveform workbench", experimentIntro = "Change bit depth, reference voltage and digital code to calculate ideal output voltage and step size.",
    modelCaveat = "Ideal unipolar DAC model. It does not simulate offset, gain error, nonlinearity, noise, output impedance or a real reconstruction filter.",
    experimentPrompts = listOf("How many output codes does an 8-bit DAC provide?", "What happens to LSB step size when resolution increases?", "Why does filtered PWM still differ from a true DAC?"),
    buildHeading = "Generate a low-voltage filtered PWM signal", buildIntro = "Use a PWM-capable microcontroller pin and a simple RC low-pass filter.",
    components = listOf("Arduino-compatible board with PWM output", "10 kΩ resistor", "1 µF capacitor with suitable voltage rating", "Digital multimeter or oscilloscope", "Optional buffer amplifier with suitable supply and input/output range"),
    safetyNote = "Use only extra-low-voltage signals. Check the board output rating and do not connect the filtered signal to an input that exceeds its permitted range.",
    wiring = listOf(LessonWire("PWM output pin", "Through 10 kΩ resistor to filter output node"), LessonWire("Capacitor", "From filter output node to GND"), LessonWire("Measurement", "Measure output node relative to circuit GND")),
    wiringNote = "Change PWM duty cycle and observe average voltage and ripple. A larger RC time constant smooths more but responds more slowly.",
    observations = listOf("An 8-bit DAC has 256 possible codes.", "Increasing bit depth reduces the ideal output step size for the same reference.", "A low-pass filter reduces PWM ripple but introduces response delay."),
    troubleshooting = listOf(LessonTrouble("Output remains digital-looking", "Check filter wiring, cutoff frequency and measurement timebase."), LessonTrouble("Output changes too slowly", "Reduce the RC time constant while considering ripple trade-offs."), LessonTrouble("Output does not reach expected voltage", "Check duty cycle, reference/supply level, output loading and board pin capability.")),
    quiz = LessonQuiz("DAC check", "Apply the resolution relationship.", "How many codes are available in an 8-bit DAC?", listOf("8", "128", "256"), 2, "Correct. 2^8 = 256 codes.", "Not quite. An 8-bit DAC has 2^8 = 256 possible codes.")
)

private val lesson28 = NativeLessonContent(
    moduleLabel = "MODULE 28", title = "Electronics Product Design", timeText = "About 60–75 minutes",
    learnHeading = "Start with a real need, not a favourite component",
    learnIntro = "A useful product solves a defined problem for a particular user in a real environment, within cost, power, safety and maintenance constraints.",
    concepts = listOf(
        LessonConcept("Define measurable requirements", listOf("Separate the user's need from a proposed technical solution. A need describes the outcome; a sensor or microcontroller is only one possible implementation.", "Requirements should be testable. Replace vague terms such as fast, accurate, low-power or cheap with measurable limits and a verification method.", "Include function, performance, power, environment, usability, cost, service and safety requirements.")),
        LessonConcept("Architecture and component selection", listOf("Create a block diagram showing power, sensors, controller, drivers, communication and user interface. Consider signal paths and power paths separately.", "Choose components by datasheet limits: voltage, current, accuracy, timing, environment, package, availability and lifecycle.", "Check interfaces, connectors, cable length, startup, shutdown and fault behaviour before detailed PCB design.")),
        LessonConcept("Prototype, verify and iterate", listOf("Build risky subsystems first, then integrate hardware, firmware and enclosure. Record design decisions and revisions.", "Create acceptance tests for normal operation, edge cases, sensor disconnection, power interruption and recovery.", "A successful prototype is supported by test evidence, a bill of materials, service notes and a clear list of limitations."))
    ),
    callout = "Do not assume software alone can make a hazardous actuator safe. Identify hazards early and use appropriate independent protection and qualified review.",
    glossary = listOf(LessonTerm("Requirement", "A testable statement describing what the product must do or a constraint it must respect."), LessonTerm("Architecture", "The major functional blocks and their interfaces."), LessonTerm("BOM", "Bill of materials listing parts and quantities."), LessonTerm("Verification", "Evidence that a design meets its specified requirements."), LessonTerm("Acceptance criterion", "A measurable condition used to decide whether a test passes.")),
    experimentHeading = "Product requirement builder", experimentIntro = "Draft a measurable requirement and choose how you would verify it.",
    modelCaveat = "Planning aid only. Engineering review is needed to decide whether targets are safe, useful and achievable.",
    experimentPrompts = listOf("Why should a design brief describe the user problem before naming a microcontroller?", "What makes a requirement testable?", "Why should fault behaviour be included before the prototype is complete?"),
    buildHeading = "Create a one-page product design brief", buildIntro = "Choose a small monitoring product and document the first verifiable prototype.",
    components = listOf("User/problem statement", "Functional block diagram", "Draft requirements and acceptance criteria", "Component shortlist with datasheet links", "Risk and fault checklist", "Bill of materials and prototype test plan"),
    safetyNote = "For products involving mains, batteries with high fault energy, heaters, pumps or moving machinery, obtain appropriate safety and regulatory review before deployment.",
    wiring = listOf(LessonWire("Need", "Define the user, context and desired outcome"), LessonWire("Requirements", "Set measurable targets and limits"), LessonWire("Architecture", "Map power, signals, control and interfaces"), LessonWire("Prototype", "Build and test the highest-risk subsystem first"), LessonWire("Verification", "Record evidence against every acceptance criterion")),
    wiringNote = "Keep a revision log: what changed, why it changed, which test exposed the issue and what evidence shows the correction worked.",
    observations = listOf("A requirement should include a target and a verification method.", "Architecture reveals missing interfaces before wiring begins.", "Test evidence makes a prototype easier to improve and hand over."),
    troubleshooting = listOf(LessonTrouble("Scope keeps expanding", "Return to the user need and define what is outside the first version."), LessonTrouble("Parts do not work together", "Check voltage levels, current, timing, connectors and datasheet conditions."), LessonTrouble("Prototype works only once", "Repeat tests under varied conditions and record power, environment and fault behaviour.")),
    quiz = LessonQuiz("Product design check", "Choose a useful design requirement.", "Which is the most testable requirement?", listOf("The device should be very fast", "The display should update at least once every 2 seconds", "The device should look modern"), 1, "Correct. It gives a measurable update interval.", "Not quite. A good requirement defines a measurable target.")
)

private val lesson29 = NativeLessonContent(
    moduleLabel = "MODULE 29", title = "Applied Electronics Projects", timeText = "About 60–90 minutes per project brief",
    learnHeading = "Turn knowledge into a working, testable system",
    learnIntro = "A project is more than connecting components until something moves or lights up. Define a need, select suitable parts, build deliberately and collect evidence.",
    concepts = listOf(
        LessonConcept("Choose a project and define success", listOf("Possible briefs include a room environment monitor, tank-level monitor, line-following rover, closed-loop motor controller, local IoT dashboard or low-voltage test station.", "Define the user, operating environment, measurable outcome, budget and safety boundaries before selecting components.", "Start with a reliable first version. A simple design with clear evidence is more valuable than a complicated prototype whose behaviour cannot be explained.")),
        LessonConcept("Design, build and integrate", listOf("Draw a block diagram and list signal interfaces, voltage levels, power requirements and actuator drivers.", "Prove risky subsystems separately. Validate sensors, drivers, communication and firmware before combining them.", "Use connectors, cable routing, mounting and enclosure design that support safe testing and maintenance.")),
        LessonConcept("Verify and document", listOf("Test normal operation, edge cases, startup, shutdown, sensor disconnection, power interruption and recovery.", "Record expected result, measured result, conditions, pass/fail and corrective action. Repeat tests after each revision.", "Present the project with a block diagram, parts list, wiring, firmware, demonstration and honest limitations."))
    ),
    callout = "Treat every project as a prototype until its safety, reliability and operating limits have been properly verified. Do not deploy an educational build as a life-safety or mains-control product.",
    glossary = listOf(LessonTerm("Prototype", "An early implementation used to test an idea or design."), LessonTerm("Subsystem", "A smaller functional part of a larger system."), LessonTerm("Integration", "Combining subsystems and verifying that their interfaces work."), LessonTerm("Test evidence", "Recorded measurements, observations or results showing whether a requirement passed."), LessonTerm("Revision", "A controlled change to hardware, firmware or documentation.")),
    experimentHeading = "Project planning and verification workbench", experimentIntro = "Choose a project, set a measurable target and define a test that could prove it works.",
    modelCaveat = "Project planning assistant. It does not simulate the physical system or replace detailed design, calculations and risk assessment.",
    experimentPrompts = listOf("What evidence would prove a tank-level indicator is accurate enough for its intended use?", "Why should a motor driver be tested before connecting the complete robot?", "What should be recorded when a test fails?"),
    buildHeading = "Select a project brief and plan its first milestone", buildIntro = "Use one of the project pathways as a starting point and adapt it to your tools and context.",
    components = listOf("Smart room monitor: temperature/humidity sensor, light sensor, controller and display", "Tank-level monitor: range or level sensor, controller, indicators and protected supply", "Line-following rover: reflectance sensors, motor driver, chassis and controller", "Closed-loop motor controller: encoder motor, rated driver and feedback firmware", "Local IoT dashboard: ESP32, sensor, local network and browser interface", "Low-voltage test station: protected supply, measurement input and display"),
    safetyNote = "Match all component ratings and use protected supplies. Keep robots at low speed in a controlled area. Never connect beginner project wiring directly to mains or use it as a safety-critical controller.",
    wiring = listOf(LessonWire("01 · Define", "Write the problem, user, constraints and measurable acceptance criteria"), LessonWire("02 · Design", "Draw power, sensor, controller, driver and interface blocks"), LessonWire("03 · Build", "Prove each subsystem independently before integration"), LessonWire("04 · Verify", "Test normal cases, edge cases and fault responses"), LessonWire("05 · Document", "Save wiring, code, BOM, test results and known limitations")),
    wiringNote = "A project is ready to demonstrate when another person can understand its purpose, reproduce the build and see evidence that the stated requirements were tested.",
    observations = listOf("A block diagram exposes missing power and signal interfaces.", "Subsystem testing makes faults easier to isolate.", "A clear test record turns a demonstration into engineering evidence."),
    troubleshooting = listOf(LessonTrouble("Project is too large to finish", "Reduce scope to one measurable core function and deliver it reliably."), LessonTrouble("Integration causes resets or noise", "Review power distribution, current demand, grounding, decoupling and cable routing."), LessonTrouble("Demo works but evidence is missing", "Repeat the test with recorded conditions, measurements and acceptance criteria.")),
    quiz = LessonQuiz("Applied project check", "Choose the best engineering workflow.", "What should happen before integrating all project subsystems?", listOf("Prove each risky subsystem independently", "Hide all wiring", "Skip the test plan"), 0, "Correct. Independent subsystem tests reduce integration risk.", "Not quite. Prove the risky subsystems separately before integration.")
)

@Composable
fun NativeLaterLessonCScreen(padding: PaddingValues, lessonNumber: Int, onBack: () -> Unit) {
    val content = when (lessonNumber) {
        24 -> lesson24; 25 -> lesson25; 26 -> lesson26; 27 -> lesson27; 28 -> lesson28; 29 -> lesson29
        else -> return
    }
    NativeLessonScreen(padding, content, onBack, experiment = { LaterLessonCPractice(lessonNumber) })
}

@Composable
private fun ColumnScope.LaterLessonCPractice(number: Int) {
    when (number) {
        24 -> CombinationalPractice()
        25 -> SequentialPractice()
        26 -> DisplayPractice()
        27 -> DacPractice()
        28 -> ProductPractice()
        29 -> ProjectPractice()
    }
}
@Composable
private fun CSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, suffix: String, onChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = ToolInk, fontSize = 12.sp)
            Text("${"%.1f".format(value)}$suffix", color = ToolTeal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}
@Composable
private fun CResult(label: String, value: String) {
    Row(Modifier.fillMaxWidth().background(Color(0xFFF0F7F5), RoundedCornerShape(9.dp)).padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = ToolMuted, fontSize = 12.sp)
        Text(value, color = ToolInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}
@Composable
private fun CombinationalPractice() {
    var gate by remember { mutableStateOf("AND") }; var a by remember { mutableStateOf(false) }; var b by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { listOf("AND","OR","NAND","XOR").forEach { FilterChip(selected=gate==it,onClick={gate=it},label={Text(it)}) } }
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { FilterChip(selected=a,onClick={a=!a},label={Text("A ${if(a) 1 else 0}")}); FilterChip(selected=b,onClick={b=!b},label={Text("B ${if(b) 1 else 0}")}) }
    val y=when(gate) { "AND"->a&&b; "OR"->a||b; "NAND"->!(a&&b); else->a.xor(b) }
    CResult("Output Y",if(y) "HIGH (1)" else "LOW (0)")
    CResult("Half-adder sum",if(a.xor(b)) "1" else "0"); CResult("Half-adder carry",if(a&&b) "1" else "0")
}
@Composable
private fun SequentialPractice() {
    var type by remember { mutableStateOf("D") }; var d by remember { mutableStateOf(false) }; var j by remember { mutableStateOf(false) }; var k by remember { mutableStateOf(false) }; var q by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { listOf("D","JK","T").forEach { FilterChip(selected=type==it,onClick={type=it},label={Text(it)}) } }
    if(type=="D") FilterChip(selected=d,onClick={d=!d},label={Text("D = ${if(d) 1 else 0}")})
    if(type=="JK") { Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) { FilterChip(selected=j,onClick={j=!j},label={Text("J = ${if(j) 1 else 0}")}); FilterChip(selected=k,onClick={k=!k},label={Text("K = ${if(k) 1 else 0}")}) } }
    if(type=="T") FilterChip(selected=d,onClick={d=!d},label={Text("T = ${if(d) 1 else 0}")})
    FilterChip(selected=true,onClick={ q=when(type) { "D"->d; "T"->if(d) !q else q; else->when { !j&&!k->q; !j&&k->false; j&&!k->true; else->!q } } },label={Text("Apply rising clock edge")})
    CResult("Stored Q",if(q) "1" else "0"); CResult("Complement Q̅",if(q) "0" else "1")
    Text("Input changes alone do not update an edge-triggered flip-flop; apply a clock edge to sample the selected input rule.",color=ToolMuted,fontSize=12.sp)
}
@Composable
private fun DisplayPractice() {
    var digit by remember { mutableStateOf(8f) }; var common by remember { mutableStateOf("Cathode") }
    CSlider("Decimal digit",digit,0f..9f,"") { digit=it.roundToInt().toFloat() }
    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) { FilterChip(selected=common=="Cathode",onClick={common="Cathode"},label={Text("Common cathode")}); FilterChip(selected=common=="Anode",onClick={common="Anode"},label={Text("Common anode")}) }
    val patterns=listOf("abcdef","bc","abdeg","abcdg","bcfg","acdfg","acdefg","abc","abcdefg","abcdfg")
    CResult("Segments ON",patterns[digit.roundToInt()]); CResult("Drive convention",if(common=="Cathode") "Active HIGH" else "Active LOW")
    Text("Segment names are a–g. Verify the physical display's pinout and current requirements from its datasheet.",color=ToolMuted,fontSize=12.sp)
}
@Composable
private fun DacPractice() {
    var bits by remember { mutableStateOf(8f) }; var ref by remember { mutableStateOf(5f) }; var code by remember { mutableStateOf(128f) }
    CSlider("Resolution",bits,4f..12f," bit") { bits=it.roundToInt().toFloat(); code=code.coerceAtMost(2f.pow(bits)-1f) }
    CSlider("Reference voltage",ref,1f..5f," V") { ref=it }; CSlider("Digital code",code,0f..(2f.pow(bits)-1f),"") { code=it.roundToInt().toFloat() }
    val levels=2f.pow(bits); val step=ref/levels; val output=code*step
    CResult("Available codes",levels.roundToInt().toString()); CResult("Ideal LSB step","${"%.4f".format(step)} V"); CResult("Ideal output","${"%.3f".format(output)} V")
    LinearProgressIndicator(progress={code/(levels-1f)},modifier=Modifier.fillMaxWidth(),color=ToolTeal)
}
@Composable
private fun ProductPractice() {
    var target by remember { mutableStateOf(20f) }; var interval by remember { mutableStateOf(2f) }; var method by remember { mutableStateOf("Measured test") }
    CSlider("Target threshold",target,5f..95f,"%") { target=it }; CSlider("Update interval",interval,0.5f..10f," s") { interval=it }
    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) { listOf("Measured test","Inspection","User trial").forEach { FilterChip(selected=method==it,onClick={method=it},label={Text(it)}) } }
    CResult("Draft requirement","Warning at or below ${target.roundToInt()}%")
    CResult("Verification method",method); CResult("Update interval","At least every ${"%.1f".format(interval)} s")
    Text("A requirement is stronger when its target, operating conditions and pass/fail method are all explicit.",color=ToolMuted,fontSize=12.sp)
}
@Composable
private fun ProjectPractice() {
    var project by remember { mutableStateOf("Room monitor") }; var stage by remember { mutableStateOf("Define") }
    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) { listOf("Room monitor","Tank monitor","Rover","Motor controller","IoT dashboard").forEach { FilterChip(selected=project==it,onClick={project=it},label={Text(it)}) } }
    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) { listOf("Define","Design","Build","Verify","Document").forEach { FilterChip(selected=stage==it,onClick={stage=it},label={Text(it)}) } }
    val task=when(stage) { "Define"->"Write the user need and measurable acceptance criteria."; "Design"->"Draw the block diagram and check interfaces and ratings."; "Build"->"Prove each risky subsystem independently."; "Verify"->"Test normal, edge and fault conditions and record results."; else->"Save wiring, firmware, BOM, test evidence and limitations." }
    CResult("Selected project",project); CResult("Current stage",stage)
    Text(task,color=ToolInk,fontSize=13.sp)
}
