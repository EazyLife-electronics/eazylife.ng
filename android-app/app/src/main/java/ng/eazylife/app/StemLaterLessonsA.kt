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
import kotlin.math.roundToInt

private val lesson11 = NativeLessonContent(
    moduleLabel = "MODULE 11", title = "Power Supplies and Voltage Regulation", timeText = "About 55–65 minutes",
    learnHeading = "Deliver the right power to the load",
    learnIntro = "A power supply must provide the correct voltage, current capability, polarity, stability and protection for the circuit it serves.",
    concepts = listOf(
        LessonConcept("Rectification and smoothing", listOf("A bridge rectifier uses four diodes so both halves of an AC waveform produce current in the same direction through the load.", "A reservoir capacitor charges near rectified peaks and supplies the load between peaks. The result is smoother DC with ripple, not perfectly flat voltage.", "For full-wave rectification, ripple frequency is twice the AC frequency: 100 Hz from 50 Hz mains or 120 Hz from 60 Hz mains. Practical exercises here use only isolated extra-low-voltage sources.")),
        LessonConcept("Linear regulation", listOf("A 7805-style linear regulator maintains a nominal output by dissipating the input-output voltage difference as heat.", "Approximate regulator dissipation is P = (Vin − Vout) × Iout. Check dropout/headroom, current limit, thermal resistance and heatsink requirements.", "A regulator cannot maintain its output if the input falls below its required operating headroom.")),
        LessonConcept("Switch-mode supplies and testing", listOf("Buck converters step a DC voltage down efficiently by switching energy through an inductor and capacitor. Boost converters step voltage up; buck-boost designs can do both.", "Switch-mode designs are efficient but require attention to switching ripple, layout, electromagnetic interference, current limits and thermal behaviour.", "Measure output voltage, ripple under load, startup behaviour and load regulation. Choose a supply by its real continuous and peak load needs, not its label alone."))
    ),
    callout = "Never connect a breadboard, exposed rectifier or regulator circuit directly to household mains. Use a certified isolated adapter or a current-limited extra-low-voltage bench supply.",
    glossary = listOf(LessonTerm("Rectification", "Conversion of AC into unidirectional, pulsating voltage."), LessonTerm("Ripple", "Periodic variation remaining on a DC output."), LessonTerm("Dropout", "The minimum input-output headroom needed for a regulator to maintain regulation."), LessonTerm("Load regulation", "How much output changes as load current changes."), LessonTerm("Buck converter", "A switching DC-DC converter that steps voltage down.")),
    experimentHeading = "Power supply and ripple estimator", experimentIntro = "Adjust load current, ripple target and mains frequency to estimate a reservoir capacitor for a full-wave supply.",
    modelCaveat = "Simplified C ≈ I/(fRipple × Vripple). It ignores transformer impedance, diode drops, capacitor ESR, tolerance, inrush and regulator headroom.",
    experimentPrompts = listOf("Double the load current. What happens to the required capacitance for the same ripple?", "Why is ripple frequency twice the AC frequency in a full-wave rectifier?", "Why can a linear regulator become hot?"),
    buildHeading = "Test a safe low-voltage regulated supply", buildIntro = "Compare a regulated DC adapter or a low-voltage regulator module under a known load.",
    components = listOf("Certified isolated 9–12 V DC adapter or current-limited bench supply", "5 V regulator module with verified input range", "100–330 Ω power resistor selected for safe load current", "Digital multimeter", "Optional oscilloscope with safe low-voltage probing"),
    safetyNote = "No exposed mains wiring or direct mains experiments. Resistors and regulators can become hot. Calculate load power and use suitable wattage and ventilation.",
    wiring = listOf(LessonWire("DC source positive", "Regulator input positive, within its specified range"), LessonWire("DC source negative", "Regulator GND"), LessonWire("Regulator output", "Measure output; connect the rated test load between output and GND")),
    wiringNote = "Measure output first with no load, then under a known load. If using an oscilloscope, understand the probe ground connection and keep the circuit isolated and extra-low voltage.",
    observations = listOf("Output should remain within the regulator/module specification under the chosen load.", "A larger load current increases linear-regulator heat and often increases required smoothing capacitance.", "Record input voltage, output voltage, load current and temperature together."),
    troubleshooting = listOf(LessonTrouble("Output is low", "Check input headroom, polarity, current limit, wiring and load demand."), LessonTrouble("Regulator overheats", "Calculate dissipation, reduce load or voltage drop, and use a suitable thermal design."), LessonTrouble("Output is noisy", "Check bypass capacitors, layout, grounding and whether the module is operating within its limits.")),
    quiz = LessonQuiz("Power supply check", "Think about the linear regulator's energy loss.", "A linear regulator converts much of the input-output voltage difference into:", listOf("Magnetic energy", "Heat", "Radio waves"), 1, "Correct. The pass element dissipates the voltage drop as heat.", "Not quite. Linear regulators dissipate the voltage drop as heat.")
)

private val lesson12 = NativeLessonContent(
    moduleLabel = "MODULE 12", title = "Power Supply Protection and Battery Systems", timeText = "About 55–65 minutes",
    learnHeading = "Design for faults, not only normal operation",
    learnIntro = "A source can deliver enough energy to damage wiring or equipment during a fault. Protection must be coordinated with the source, conductors, load and environment.",
    concepts = listOf(
        LessonConcept("Overcurrent and polarity protection", listOf("A fuse or breaker interrupts current when its time-current characteristic is exceeded. Its DC voltage rating and interrupting capacity matter as well as its current rating.", "Place source protection close to the energy source so the length of unprotected conductor is minimised. Select the fuse to protect wiring and equipment, not simply to match normal load current.", "Reverse-polarity protection can use a series diode or a correctly designed MOSFET ideal-diode arrangement. A simple diode introduces voltage drop and heat.")),
        LessonConcept("Battery voltage, capacity and energy", listOf("Voltage is electrical potential. Capacity in Ah describes charge delivered under stated test conditions. Energy in Wh is approximately nominal voltage × Ah.", "A battery's voltage changes with chemistry, state of charge, temperature, load and age. Runtime also depends on discharge rate, cutoff voltage and conversion losses.", "Typical nominal cell voltages differ: NiMH about 1.2 V, common Li-ion about 3.6–3.7 V, LiFePO4 about 3.2 V and lead-acid about 2 V per cell. These are reference values, not charging instructions.")),
        LessonConcept("Charging and battery management", listOf("Use a charger designed for the exact chemistry, cell count and configuration. Lithium cells require specified charge limits and appropriate protection.", "A battery management system may monitor cell voltage, current and temperature and provide balancing or fault disconnection. It does not replace correct cell selection and charging.", "Consider enclosure, ventilation where required, short-circuit protection, connector polarity, mechanical damage and end-of-life handling."))
    ),
    callout = "Never deliberately short a battery to test a fuse. Battery fault current can be extremely high. Never mix chemistries or use an incompatible charger.",
    glossary = listOf(LessonTerm("Ah", "Ampere-hour capacity under stated discharge conditions."), LessonTerm("Wh", "Watt-hour, a unit of energy."), LessonTerm("BMS", "Battery management system for monitoring and protection."), LessonTerm("Interrupting capacity", "The maximum fault current a protective device can safely interrupt at its rated voltage."), LessonTerm("CC/CV", "Constant-current then constant-voltage charging profile used by many lithium-ion chargers.")),
    experimentHeading = "Battery pack and runtime calculator", experimentIntro = "Choose a cell arrangement and load to estimate nominal voltage, capacity and ideal runtime.",
    modelCaveat = "Ideal estimates only. Real usable capacity depends on chemistry, discharge rate, temperature, ageing, cutoff and converter efficiency. Do not use this calculator as a charging or protection design.",
    experimentPrompts = listOf("What changes when identical cells are connected in series?", "What changes when identical cells are connected in parallel?", "Why does a battery capacity label not guarantee the same runtime in every device?"),
    buildHeading = "Inspect a protected low-voltage battery pack", buildIntro = "Use a commercially protected pack and measure it without opening or modifying it.",
    components = listOf("Commercially protected low-voltage battery pack", "Compatible manufacturer-approved charger", "Digital multimeter with insulated probes", "Known low-current DC load within pack ratings", "Fuse or protected test lead rated for the setup"),
    safetyNote = "Do not dismantle, puncture, crush, heat or short cells. Stop using swollen, leaking, damaged or unusually hot batteries. Follow the manufacturer's storage, charging and disposal instructions.",
    wiring = listOf(LessonWire("Battery positive", "Protected test lead/fuse then rated load positive"), LessonWire("Battery negative", "Load negative"), LessonWire("Multimeter", "Measure pack voltage in parallel; measure current only with a correctly fused meter in series")),
    wiringNote = "Record pack voltage at rest and under a modest rated load. Do not intentionally discharge below the manufacturer's cutoff.",
    observations = listOf("Series connection increases pack voltage while Ah capacity remains that of one matched string.", "Parallel connection increases Ah capacity while nominal voltage remains that of one matched cell.", "Voltage sag under load is affected by internal resistance and state of charge."),
    troubleshooting = listOf(LessonTrouble("Pack voltage is unexpectedly low", "Stop the test and check the pack specification, state of charge and protection status."), LessonTrouble("Pack becomes warm", "Disconnect the load. Check current, wiring and battery condition; do not continue if heating is abnormal."), LessonTrouble("Charger does not start", "Verify chemistry, cell count, connector polarity and charger compatibility. Never bypass the BMS.")),
    quiz = LessonQuiz("Battery systems check", "Distinguish capacity from energy.", "For a rough nominal energy estimate, which relationship is used?", listOf("Wh ≈ V × Ah", "Wh ≈ V ÷ Ah", "Wh ≈ Ah ÷ V"), 0, "Correct. Multiply nominal voltage by ampere-hour capacity.", "Not quite. Nominal watt-hours are approximately volts multiplied by ampere-hours.")
)

private val lesson13 = NativeLessonContent(
    moduleLabel = "MODULE 13", title = "Workshop Practice, Soldering and PCB Fundamentals", timeText = "About 60–75 minutes",
    learnHeading = "Build neatly, inspect carefully and test methodically",
    learnIntro = "Workshop practice is a repeatable process: plan, identify, prepare, assemble, inspect, test and document.",
    concepts = listOf(
        LessonConcept("Choose a construction method", listOf("A solderless breadboard is useful for temporary prototypes. Its internal clips connect groups of holes; power rails may be split, so check the actual board.", "Perfboard has isolated pads; stripboard has copper strips that may need cutting. A custom PCB provides defined tracks, pads, vias and mechanical footprints.", "Choose based on current, frequency, reliability, size, vibration, serviceability and whether the design is still changing.")),
        LessonConcept("Through-hole soldering", listOf("Heat both the component lead and copper pad, then feed electronics-grade solder into the heated joint. Solder should wet both surfaces and form a neat fillet.", "Use a suitable clean tip, stable iron stand, appropriate alloy and flux, and the lowest practical temperature that forms a quick complete joint.", "Avoid excessive heating that can lift pads or damage components. Never use plumbing acid flux on electronics.")),
        LessonConcept("PCB design and inspection", listOf("A PCB layout must match the schematic electrically and the real components mechanically. Check footprint pitch, polarity, connector orientation, clearance and mounting.", "Inspect solder joints for incomplete wetting, bridges, cracks and disturbed pads. Use continuity checks only when the circuit is unpowered.", "Before first power, check for shorts between supply rails, verify component orientation and use a current-limited extra-low-voltage supply."))
    ),
    callout = "Use eye protection when trimming leads, keep the hot iron in its stand, and use effective local fume extraction. Keep solder fumes away from your breathing zone.",
    glossary = listOf(LessonTerm("Wetting", "Solder spreading and bonding to a clean heated metal surface."), LessonTerm("Flux", "A material that helps remove oxides during soldering."), LessonTerm("Perfboard", "A board with isolated holes/pads for hand-built circuits."), LessonTerm("Footprint", "The PCB pad and outline pattern for a component."), LessonTerm("Solder bridge", "Unwanted solder connecting adjacent pads or tracks.")),
    experimentHeading = "Solder joint inspection trainer", experimentIntro = "Select a joint condition and identify the likely cause and corrective action.",
    modelCaveat = "Visual learning aid only. It cannot inspect a real joint or replace magnification, electrical testing and good process control.",
    experimentPrompts = listOf("What causes a cold or poorly wetted joint?", "Why should a PCB be checked for shorts before first power?", "Why is local fume extraction important?"),
    buildHeading = "Practise a simple through-hole assembly", buildIntro = "Build a low-voltage LED indicator on perfboard only after checking the schematic and component polarity.",
    components = listOf("Temperature-controlled soldering station and stand", "Electronics-grade solder and flux", "Perfboard, LED and suitable series resistor", "5 V current-limited supply", "Eye protection, side cutters and fume extraction"),
    safetyNote = "Work in a ventilated area with fume extraction. Keep fingers clear of the hot tip, return the iron to its stand, and allow joints and clipped leads to cool before handling.",
    wiring = listOf(LessonWire("5 V positive", "Series resistor then LED anode"), LessonWire("LED cathode", "Supply GND"), LessonWire("Board", "Keep supply rails clearly labelled and inspect for bridges before power")),
    wiringNote = "Use a multimeter to check continuity and absence of a rail-to-rail short while unpowered. Power only from a current-limited extra-low-voltage source.",
    observations = listOf("A good joint wets both pad and lead with a smooth, consistent fillet.", "A solder bridge can short adjacent nets.", "Mechanical strain relief and neat routing make a build easier to maintain."),
    troubleshooting = listOf(LessonTrouble("Solder will not wet the pad", "Clean and tin the tip, check surface cleanliness and apply suitable electronics flux."), LessonTrouble("Adjacent pads are bridged", "Disconnect power and remove excess solder using suitable braid or a solder pump."), LessonTrouble("Pad lifts from the board", "Stop heating. Review dwell time, tip size and board condition; repair only with an appropriate method.")),
    quiz = LessonQuiz("Workshop practice check", "Choose the safe first-power procedure.", "Before powering a newly soldered board, you should:", listOf("Connect the largest available supply", "Inspect polarity and check for shorts while unpowered", "Touch each joint to see if it is hot"), 1, "Correct. Inspect first, check shorts and use a current-limited supply.", "Not quite. Inspect polarity and check for shorts before first power.")
)

private val lesson14 = NativeLessonContent(
    moduleLabel = "MODULE 14", title = "Workshop Measurement and Instrumentation", timeText = "About 55–65 minutes",
    learnHeading = "A measurement is only useful when the connection is correct",
    learnIntro = "Choose the quantity, range, terminals and power state before connecting an instrument. Record units and test conditions with every result.",
    concepts = listOf(
        LessonConcept("Digital multimeter connections", listOf("Voltage is measured in parallel across two points. Current is measured in series so the load current flows through the meter.", "Resistance and continuity are measured only on an unpowered circuit after stored energy has been safely discharged.", "Move the red lead to the correct fused current socket for current measurements, and return it to the voltage socket immediately afterwards.")),
        LessonConcept("Oscilloscope fundamentals", listOf("An oscilloscope displays voltage against time. Vertical scale is volts per division; horizontal scale is time per division.", "Frequency is the inverse of period: f = 1/T. Triggering stabilises a repeating waveform on the display.", "A standard grounded oscilloscope probe ground clip is usually connected to protective earth. Never attach it to an arbitrary live node.")),
        LessonConcept("Signal generators and uncertainty", listOf("A signal generator can provide sine, square and other waveforms with adjustable amplitude, frequency and offset.", "Probe attenuation, input impedance, bandwidth, sampling rate, resolution and calibration affect the measurement.", "Record range, units, probe setting, circuit state and measurement uncertainty. A displayed number is not the whole story."))
    ),
    callout = "Never place a multimeter in current mode directly across a battery or supply. This creates a near-short through the meter and can damage equipment or cause injury. Mains and high-energy circuits are outside this beginner workshop.",
    glossary = listOf(LessonTerm("DMM", "Digital multimeter for voltage, current, resistance and other measurements."), LessonTerm("Timebase", "The oscilloscope's horizontal time scale."), LessonTerm("Trigger", "A condition used to start each oscilloscope sweep at a repeatable point."), LessonTerm("Bandwidth", "The frequency range over which an instrument meets its specified response."), LessonTerm("Uncertainty", "A quantified range describing doubt in a measurement result.")),
    experimentHeading = "Oscilloscope timebase and frequency trainer", experimentIntro = "Adjust signal frequency and time per division to see how many cycles fit on the display.",
    modelCaveat = "Conceptual display calculation. It does not model probe loading, sampling, aliasing, bandwidth, noise or trigger stability.",
    experimentPrompts = listOf("If period is 10 ms, what is the frequency?", "What happens to the number of displayed cycles when time per division increases?", "Why must the oscilloscope ground clip not be attached to an arbitrary live node?"),
    buildHeading = "Measure a safe low-voltage square wave", buildIntro = "Use a microcontroller output or isolated function generator at extra-low voltage.",
    components = listOf("Digital multimeter with intact fused current input", "Oscilloscope and correctly rated probe", "Arduino or isolated low-voltage square-wave generator", "Breadboard and jumper wires", "100–1,000 Ω test resistor"),
    safetyNote = "Use only isolated extra-low-voltage signals. Inspect probes and leads. Understand the earth-referenced oscilloscope ground before connecting it. No household mains or inverter internals.",
    wiring = listOf(LessonWire("Signal output", "Oscilloscope probe tip and DMM voltage probe"), LessonWire("Signal ground", "Probe ground clip only when confirmed to be the circuit's safe reference"), LessonWire("DMM", "Voltage mode in parallel; current mode only in series with a correctly fused input")),
    wiringNote = "Measure a known square-wave frequency with the DMM if supported, then use the scope cursors/timebase to estimate period and frequency.",
    observations = listOf("A 1 kHz signal has a period of 1 ms.", "Increasing time per division shows a longer time interval across the screen.", "Probe attenuation settings must match the oscilloscope channel setting."),
    troubleshooting = listOf(LessonTrouble("No waveform visible", "Check probe attenuation, channel selection, coupling, trigger source and signal ground."), LessonTrouble("Frequency reading is unstable", "Adjust trigger level, timebase and signal amplitude; check the waveform is within instrument bandwidth."), LessonTrouble("DMM fuse blows", "Review current measurement connection. Never connect current mode directly across a source.")),
    quiz = LessonQuiz("Instrumentation check", "Select the correct meter connection.", "How should voltage be measured across a resistor?", listOf("In series with the resistor", "In parallel across the resistor", "By shorting the meter probes together"), 1, "Correct. Voltage is measured in parallel.", "Not quite. Connect the voltmeter in parallel across the resistor.")
)

private val lesson15 = NativeLessonContent(
    moduleLabel = "MODULE 15", title = "Analog Sensors and Signal Conditioning", timeText = "About 55–65 minutes",
    learnHeading = "Turn physical changes into useful electrical signals",
    learnIntro = "Sensors respond to light, temperature, pressure, position and other quantities. Interface circuits convert their response into a signal a controller can measure.",
    concepts = listOf(
        LessonConcept("Resistive sensors and dividers", listOf("An LDR commonly decreases in resistance as light increases. An NTC thermistor commonly decreases in resistance as temperature rises.", "A divider converts a changing resistance into a voltage. With the sensor above the output node and a fixed resistor below it, Vout = Vs × Rfixed/(Rsensor + Rfixed).", "Swapping sensor and fixed resistor reverses whether output rises or falls as sensor resistance changes.")),
        LessonConcept("ADC conversion and resolution", listOf("An ADC samples an analogue voltage and represents it as a digital code. An ideal N-bit ADC has 2^N possible codes.", "For an ideal unipolar ADC, code is approximately Vin/Vref × (2^N − 1). A typical Arduino Uno uses a 10-bit ADC with codes 0–1023.", "Reference error, noise, input range, quantisation and source impedance affect real readings. Never apply a voltage above the board's permitted input range.")),
        LessonConcept("Signal conditioning", listOf("A low-pass RC filter can reduce high-frequency noise. A buffer can prevent a sensor divider from being loaded by the next stage.", "Thermistors are nonlinear; accurate temperature conversion needs a calibration model such as a beta equation or Steinhart-Hart coefficients.", "Use suitable protection and filtering for long sensor wires, noisy motors and real-world environments."))
    ),
    callout = "Check the sensor and microcontroller datasheets. Keep ADC inputs within the board's allowed voltage range and use a common reference only where the circuit design requires it.",
    glossary = listOf(LessonTerm("LDR", "Light-dependent resistor."), LessonTerm("NTC", "Negative temperature coefficient thermistor; resistance usually falls as temperature rises."), LessonTerm("ADC", "Analogue-to-digital converter."), LessonTerm("Quantisation", "Mapping a continuous input range to discrete digital codes."), LessonTerm("Signal conditioning", "Filtering, scaling, buffering or protecting a sensor signal.")),
    experimentHeading = "Sensor divider and ADC simulator", experimentIntro = "Change sensor resistance and fixed resistor values to calculate divider voltage and ideal 10-bit ADC code.",
    modelCaveat = "Ideal divider and ADC model. It does not reproduce a specific sensor's calibration curve, ADC noise, reference error or input leakage.",
    experimentPrompts = listOf("What happens to divider output when sensor resistance falls?", "How many codes does a 10-bit ADC provide?", "Why might a buffer be useful between a high-resistance sensor divider and an ADC?"),
    buildHeading = "Build an LDR voltage divider", buildIntro = "Measure light-dependent voltage with a microcontroller analogue input.",
    components = listOf("LDR with known approximate range", "10 kΩ fixed resistor", "Arduino Uno/Nano or compatible board", "Breadboard and jumper wires", "Digital multimeter"),
    safetyNote = "Use the board's specified logic supply and ADC range. Do not connect sensor inputs to an unverified external voltage. Disconnect power before changing wiring.",
    wiring = listOf(LessonWire("5 V or board logic supply", "LDR then divider output node"), LessonWire("Divider output", "Arduino analogue input A0 and fixed resistor top"), LessonWire("Fixed resistor bottom", "GND")),
    wiringNote = "With the LDR above the output node and fixed resistor below, brighter light generally raises the output voltage. Measure it with a DMM and compare to the ADC reading.",
    code = "const int sensorPin = A0;\nvoid setup() { Serial.begin(9600); }\nvoid loop() {\n  int raw = analogRead(sensorPin);\n  float voltage = raw * (5.0 / 1023.0);\n  Serial.print(raw); Serial.print(\"  \");\n  Serial.println(voltage, 3);\n  delay(250);\n}",
    codeNote = "This example assumes a 5 V ADC reference. Change the conversion to match the actual board and configured reference.",
    observations = listOf("The LDR's resistance changes with illumination.", "The divider output depends on which component is above the output node.", "ADC code is a quantised representation of the analogue voltage."),
    troubleshooting = listOf(LessonTrouble("ADC always reads maximum", "Check divider wiring, input voltage range and whether the sensor node is connected to the ADC."), LessonTrouble("Reading is noisy", "Shorten wiring, add appropriate filtering and keep sensor wires away from motor leads."), LessonTrouble("Light response is reversed", "Swap the sensor and fixed resistor positions or invert the software mapping.")),
    quiz = LessonQuiz("Analog sensing check", "Recall the ideal ADC code range.", "A 10-bit ADC has how many possible codes?", listOf("10", "256", "1,024"), 2, "Correct. A 10-bit ADC has 2^10 = 1,024 codes.", "Not quite. 2^10 gives 1,024 possible codes, numbered 0 to 1,023.")
)

private val lesson16 = NativeLessonContent(
    moduleLabel = "MODULE 16", title = "Digital Sensors and Communication Interfaces", timeText = "About 55–65 minutes",
    learnHeading = "Move data reliably between devices",
    learnIntro = "Digital sensors provide logic states, pulses or structured data. The electrical interface and communication protocol must both be compatible.",
    concepts = listOf(
        LessonConcept("Logic levels and digital outputs", listOf("Digital LOW and HIGH are voltage ranges defined by the device, not universal exact voltages. Check input thresholds and output ratings.", "Open-collector/open-drain outputs need a pull-up resistor to a permitted logic rail. Push-pull outputs actively drive both HIGH and LOW.", "A 5 V output can damage a 3.3 V-only input. Use a suitable level shifter or divider when the datasheets require it.")),
        LessonConcept("I²C, SPI and UART", listOf("I²C uses SDA and SCL with device addresses and commonly needs pull-up resistors. Multiple devices can share the bus when addresses and electrical loading permit.", "SPI uses clock, controller-out/controller-in data lines and a chip-select for each peripheral. It is often fast but uses more wires.", "UART is asynchronous serial communication using TX and RX, with matching baud rate, data format and common reference. Cross TX to RX between devices.")),
        LessonConcept("Reliable sensor communication", listOf("Check voltage levels, pin mapping, bus speed, pull-ups, address conflicts and cable length.", "Read datasheets for timing, startup delays, register maps and error behaviour. A successful electrical connection does not guarantee correct data interpretation.", "Handle missing, stale or out-of-range readings in software. Use timeouts and clear fault states rather than silently treating invalid data as zero."))
    ),
    callout = "Before connecting boards, verify logic voltage compatibility. Never assume a 5 V-tolerant input, pull-up voltage or sensor pin order without checking the datasheets.",
    glossary = listOf(LessonTerm("Pull-up", "A resistor that holds a signal at a defined HIGH level when no device pulls it LOW."), LessonTerm("I²C", "Two-wire addressed serial bus using SDA and SCL."), LessonTerm("SPI", "Synchronous serial interface using clock, data and chip-select."), LessonTerm("UART", "Asynchronous serial interface using TX and RX."), LessonTerm("Level shifter", "Circuit that translates between different logic-voltage domains.")),
    experimentHeading = "Digital bus message trainer", experimentIntro = "Select a bus and change its configuration to see which compatibility checks are required.",
    modelCaveat = "Protocol learning model, not an electrical timing simulator. It does not model rise time, capacitance, arbitration or signal integrity.",
    experimentPrompts = listOf("Which two signals form a basic I²C bus?", "Why must UART devices use matching baud rates?", "What can happen if a 5 V signal is connected to a 3.3 V-only input?"),
    buildHeading = "Connect an I²C sensor module", buildIntro = "Use a known 3.3 V or 5 V compatible module and confirm its address and pinout.",
    components = listOf("Arduino-compatible board", "I²C sensor breakout with documented logic voltage", "Suitable level shifter if required", "Jumper wires and multimeter"),
    safetyNote = "Check whether the breakout already includes pull-ups and what voltage they connect to. Do not pull a 3.3 V sensor bus up to 5 V unless its datasheet permits it.",
    wiring = listOf(LessonWire("Controller SDA", "Sensor SDA through compatible level domain"), LessonWire("Controller SCL", "Sensor SCL through compatible level domain"), LessonWire("Supply and GND", "Use the sensor's specified supply and a common reference where required")),
    wiringNote = "Run an I²C scanner or use the library example, confirm the address, then read a documented register and validate the returned range.",
    observations = listOf("I²C devices share SDA and SCL but need unique addresses on the same bus.", "SPI peripherals use chip-select to identify the active device.", "UART transmit and receive lines are crossed between devices."),
    troubleshooting = listOf(LessonTrouble("I²C device not found", "Check power, common ground, SDA/SCL pins, pull-ups and the address."), LessonTrouble("UART text is unreadable", "Check baud rate, data format, TX/RX crossover and logic voltage."), LessonTrouble("Sensor values are implausible", "Check register format, byte order, scaling, startup timing and sensor configuration.")),
    quiz = LessonQuiz("Digital interface check", "Identify the I²C signal pair.", "Which two signals form a basic I²C bus?", listOf("TX and RX", "SDA and SCL", "MOSI and MISO only"), 1, "Correct. I²C uses SDA for data and SCL for clock.", "Not quite. I²C uses SDA and SCL.")
)

private val lesson17 = NativeLessonContent(
    moduleLabel = "MODULE 17", title = "Microcontrollers and Embedded Programming", timeText = "About 60–70 minutes",
    learnHeading = "A microcontroller combines computing and hardware interfaces",
    learnIntro = "A microcontroller integrates a processor, memory and peripherals so firmware can sense inputs, make decisions and control outputs.",
    concepts = listOf(
        LessonConcept("Core architecture and pins", listOf("The CPU executes instructions. Flash stores program code, SRAM stores working data and EEPROM or emulated non-volatile storage can retain selected values.", "GPIO pins can read digital inputs or drive digital outputs within strict current and voltage limits. They are not general-purpose power supplies.", "ADC peripherals measure analogue voltages; PWM timers create controlled digital pulse trains; communication peripherals support I²C, SPI and UART.")),
        LessonConcept("Firmware structure", listOf("setup() runs once in a typical Arduino sketch; loop() repeats. Initialise hardware deliberately and keep repeated tasks responsive.", "Use functions to separate sensor reading, validation, control decisions and output updates. Avoid long blocking delays when several tasks must respond promptly.", "Use constants for pin assignments, meaningful names and comments that explain design decisions rather than restating code.")),
        LessonConcept("Timers, interrupts and memory", listOf("Timers support periodic tasks, PWM and time measurement. Interrupts respond to events such as encoder edges, but interrupt routines should be short.", "Use volatile for variables shared with interrupt routines where appropriate, and protect multi-byte shared values when atomic access is required.", "Watch memory use, stack depth, serial buffer limits and timing. Test startup, reset, disconnect and fault conditions."))
    ),
    callout = "Check the exact board's voltage, pin current, total port current and peripheral limits. Do not drive motors, relays or high-current LEDs directly from GPIO.",
    glossary = listOf(LessonTerm("GPIO", "General-purpose input/output pin."), LessonTerm("PWM", "Pulse-width modulation, a controlled digital pulse train."), LessonTerm("ISR", "Interrupt service routine."), LessonTerm("Flash", "Non-volatile memory commonly used to store program code."), LessonTerm("Watchdog", "A timer that can reset a system if firmware stops servicing it.")),
    experimentHeading = "Microcontroller PWM workbench", experimentIntro = "Change PWM duty cycle and frequency to explore the difference between HIGH time and average output.",
    modelCaveat = "Ideal PWM average model. It does not simulate pin drive limits, timer resolution, switching edges, load dynamics or analogue filtering.",
    experimentPrompts = listOf("What is the average ideal voltage of 5 V PWM at 40% duty?", "Why does PWM remain a digital signal even when a meter displays an average voltage?", "Why should an ISR be kept short?"),
    buildHeading = "Program a responsive LED indicator", buildIntro = "Use a PWM-capable pin and a correctly sized series resistor.",
    components = listOf("Arduino Uno/Nano or compatible board", "LED and 220–1,000 Ω series resistor", "Pushbutton and 10 kΩ pull-down if using an external input", "USB or current-limited board supply", "Breadboard and jumper wires"),
    safetyNote = "Keep all connections within board logic limits. Use a resistor with the LED. Disconnect power before rewiring and do not connect loads that exceed GPIO ratings.",
    wiring = listOf(LessonWire("PWM pin 9", "Series resistor then LED anode"), LessonWire("LED cathode", "GND"), LessonWire("Optional pushbutton", "Digital input with an appropriate pull-up or pull-down")),
    code = "const int ledPin = 9;\nvoid setup() { pinMode(ledPin, OUTPUT); }\nvoid loop() {\n  for (int duty = 0; duty <= 255; duty++) {\n    analogWrite(ledPin, duty);\n    delay(8);\n  }\n  for (int duty = 255; duty >= 0; duty--) {\n    analogWrite(ledPin, duty);\n    delay(8);\n  }\n}",
    codeNote = "This uses Arduino-style 8-bit analogWrite on a PWM-capable pin. PWM frequency and resolution vary by board and pin.",
    wiringNote = "Observe LED brightness while the duty cycle changes. Use a multimeter to compare average voltage, remembering that PWM is still a switching waveform.",
    observations = listOf("At 0% duty the output is continuously LOW; at 100% it is continuously HIGH.", "At 50% duty the ideal average of a 5 V signal is 2.5 V.", "PWM frequency and resolution depend on the selected board and timer configuration."),
    troubleshooting = listOf(LessonTrouble("LED does not light", "Check pin capability, polarity, resistor and common ground."), LessonTrouble("PWM value has no effect", "Confirm the selected pin supports PWM on that board and the correct API is used."), LessonTrouble("Other timing changes unexpectedly", "Check whether a library or another feature uses the same hardware timer.")),
    quiz = LessonQuiz("Microcontroller check", "Choose the correct GPIO design principle.", "A microcontroller GPIO pin should be used to:", listOf("Power any motor directly", "Provide a logic-level control signal within pin ratings", "Replace a battery charger"), 1, "Correct. GPIO is for logic-level signals within specified ratings.", "Not quite. GPIO is a logic interface, not a general load power supply.")
)

@Composable
fun NativeLaterLessonAScreen(padding: PaddingValues, lessonNumber: Int, onBack: () -> Unit) {
    val content = when (lessonNumber) {
        11 -> lesson11; 12 -> lesson12; 13 -> lesson13; 14 -> lesson14; 15 -> lesson15; 16 -> lesson16; 17 -> lesson17
        else -> return
    }
    NativeLessonScreen(padding, content, onBack, experiment = { LaterLessonAPractice(lessonNumber) })
}

@Composable
private fun ColumnScope.LaterLessonAPractice(number: Int) {
    when (number) {
        11 -> PowerSupplyPractice()
        12 -> BatteryPractice()
        13 -> SolderPractice()
        14 -> InstrumentPractice()
        15 -> SensorPractice()
        16 -> BusPractice()
        17 -> PwmPractice()
    }
}

@Composable
private fun ASlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, suffix: String, onChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Brand.ink, fontSize = 12.sp)
            Text("${"%.1f".format(value)}$suffix", color = Brand.teal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}
@Composable
private fun AResult(label: String, value: String) {
    Row(Modifier.fillMaxWidth().background(Brand.pale, RoundedCornerShape(9.dp)).padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Brand.muted, fontSize = 12.sp)
        Text(value, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}
@Composable
private fun PowerSupplyPractice() {
    var current by remember { mutableStateOf(500f) }; var ripple by remember { mutableStateOf(1f) }; var frequency by remember { mutableStateOf(50f) }
    ASlider("Load current", current, 50f..2000f, " mA") { current = it }; ASlider("Target ripple", ripple, 0.2f..2f, " V") { ripple = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilterChip(selected = frequency == 50f, onClick = { frequency = 50f }, label = { Text("50 Hz") }); FilterChip(selected = frequency == 60f, onClick = { frequency = 60f }, label = { Text("60 Hz") }) }
    val c = current / 1000f / (2f * frequency * ripple)
    AResult("Ripple frequency", "${(frequency*2).roundToInt()} Hz"); AResult("Estimated capacitance", "${(c*1e6f).roundToInt()} µF")
}
@Composable
private fun BatteryPractice() {
    var series by remember { mutableStateOf(3f) }; var parallel by remember { mutableStateOf(2f) }; var cellV by remember { mutableStateOf(3.7f) }; var capacity by remember { mutableStateOf(2f) }; var load by remember { mutableStateOf(500f) }
    ASlider("Cells in series", series, 1f..8f, "") { series = it.roundToInt().toFloat() }; ASlider("Parallel strings", parallel, 1f..6f, "") { parallel = it.roundToInt().toFloat() }
    ASlider("Nominal cell voltage", cellV, 1.2f..3.7f, " V") { cellV = it }; ASlider("Cell capacity", capacity, 0.5f..5f, " Ah") { capacity = it }; ASlider("Load current", load, 50f..2000f, " mA") { load = it }
    AResult("Pack nominal voltage", "${"%.2f".format(series*cellV)} V"); AResult("Pack nominal capacity", "${"%.2f".format(parallel*capacity)} Ah")
    AResult("Ideal runtime", "${"%.2f".format(parallel*capacity/(load/1000f))} h")
}
@Composable
private fun SolderPractice() {
    var condition by remember { mutableStateOf("Good wetting") }
    val details = when(condition) { "Cold joint" -> "Likely cause: insufficient heat transfer or movement while cooling. Rework with a clean, suitable tip and correct technique."; "Bridge" -> "Likely cause: excess solder between adjacent pads. Disconnect power and remove the bridge with suitable braid or a solder pump."; "Overheated pad" -> "Likely cause: excessive dwell time or unsuitable tip. Stop heating and inspect for lifted copper."; else -> "A sound joint wets both lead and pad with a consistent fillet. Inspect under magnification." }
    listOf("Good wetting","Cold joint","Bridge","Overheated pad").forEach { FilterChip(selected = condition == it, onClick = { condition = it }, label = { Text(it) }) }
    AResult("Inspection note", details)
}
@Composable
private fun InstrumentPractice() {
    var frequency by remember { mutableStateOf(1000f) }; var timeDiv by remember { mutableStateOf(1f) }
    ASlider("Signal frequency", frequency, 100f..5000f, " Hz") { frequency = it }; ASlider("Time per division", timeDiv, 0.1f..5f, " ms") { timeDiv = it }
    val period = 1000f/frequency
    AResult("Signal period", "${"%.3f".format(period)} ms"); AResult("Cycles across 10 divisions", "${"%.2f".format(10f*timeDiv/period)}")
    AResult("Frequency", "${frequency.roundToInt()} Hz")
}
@Composable
private fun SensorPractice() {
    var sensor by remember { mutableStateOf(10000f) }; var fixed by remember { mutableStateOf(10000f) }; var supply by remember { mutableStateOf(5f) }
    ASlider("Sensor resistance", sensor, 500f..100000f, " Ω") { sensor = it }; ASlider("Fixed resistor", fixed, 1000f..50000f, " Ω") { fixed = it }; ASlider("Supply", supply, 3.3f..5f, " V") { supply = it }
    val v = supply*fixed/(sensor+fixed); val adc = (v/supply*1023f).roundToInt()
    AResult("Divider output", "${"%.2f".format(v)} V"); AResult("Ideal 10-bit ADC code", "$adc / 1023")
    LinearProgressIndicator(progress = { adc/1023f }, modifier = Modifier.fillMaxWidth(), color = ToolTeal)
}
@Composable
private fun BusPractice() {
    var bus by remember { mutableStateOf("I²C") }; var voltage by remember { mutableStateOf("3.3 V") }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("I²C","SPI","UART").forEach { FilterChip(selected = bus == it, onClick = { bus = it }, label = { Text(it) }) } }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("3.3 V","5 V").forEach { FilterChip(selected = voltage == it, onClick = { voltage = it }, label = { Text(it) }) } }
    val signals = when(bus) { "I²C" -> "SDA + SCL; addressed shared bus; pull-ups required."; "SPI" -> "SCLK + MOSI + MISO + chip select; synchronous."; else -> "TX + RX; matching baud and data format; crossed lines." }
    AResult("Bus signals", signals); AResult("Logic domain", voltage)
    Text("Verify both devices' input thresholds and absolute maximum ratings before connecting different logic domains.", color = Brand.muted, fontSize = 12.sp)
}
@Composable
private fun PwmPractice() {
    var supply by remember { mutableStateOf(5f) }; var duty by remember { mutableStateOf(50f) }; var frequency by remember { mutableStateOf(500f) }
    ASlider("Logic HIGH voltage", supply, 3.3f..5f, " V") { supply = it }; ASlider("PWM duty cycle", duty, 0f..100f, "%") { duty = it }; ASlider("PWM frequency", frequency, 50f..2000f, " Hz") { frequency = it }
    AResult("Ideal average voltage", "${"%.2f".format(supply*duty/100f)} V")
    AResult("HIGH time per cycle", "${"%.3f".format(duty/100f/frequency*1000f)} ms")
    LinearProgressIndicator(progress = { duty/100f }, modifier = Modifier.fillMaxWidth(), color = ToolTeal)
    Text("PWM is still a digital switching waveform. Average voltage is a useful model for some loads, not a guarantee of equivalent analogue behaviour.", color = Brand.muted, fontSize = 12.sp)
}
