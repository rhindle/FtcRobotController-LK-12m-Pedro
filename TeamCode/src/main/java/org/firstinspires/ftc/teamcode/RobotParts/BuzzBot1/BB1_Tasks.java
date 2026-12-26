package org.firstinspires.ftc.teamcode.RobotParts.BuzzBot1;

import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.RobotParts.Common.Parts;
import org.firstinspires.ftc.teamcode.RobotParts.Common.StateMachine;

public class BB1_Tasks {

    public static Parts parts;

    public static StateMachine smIntakeOn;
    static StateMachine smIntakeOff;
    static StateMachine smRelax;
    static StateMachine smLaunch;
    static StateMachine smSpinDown;
    static StateMachine smInitServos;
    static StateMachine smUnpauseTurret;
    static StateMachine smIntakeAutoStop;
    static StateMachine smShowAlliance;

    public static void setup(Parts p) {
        parts = p;
    }

    public static void initialize(){
        buildStateMachines();
    }

    static void buildStateMachines() {
        StateMachine task;

        smIntakeOn = new StateMachine("intakeOn");
        task = smIntakeOn;
        task.setGroups("intake");  // will be killed by
        //task.setStopGroups("launcher", "green");    // groups to kill
        //task.setMemberGroups("all", "green");  // will be killed by
        task.setAutoRestart(false);
        //task.setStopRunnable( () -> {} );
        //task.setTimeLimit(5000);
        //task.setTimeoutRunnable( () -> {} );
        //task.setEndCriteria( () -> false );
        //task.setEndCriteriaRunnable( () -> {} );
        task.addRunOnce(() -> BB1_Turret.pauseTurret(true));  // todo: see if this works well
        task.addRunOnce(BB1_Intake::transferOff);
        task.addRunOnce(BB1_Intake::gateClose);
        task.addWaitFor(() -> BB1_Intake.servoGate.isDone()); // && BB1_Intake.servoGateR.isDone());
        task.addRunOnce(BB1_Intake::intakeOn);
        task.addRunOnce(() -> smIntakeAutoStop.restart());  // throws a null with :: notation

        smIntakeOff = new StateMachine("intakeOff");
        task = smIntakeOff;
        task.setGroups("intake");  // will be killed by
        task.setAutoRestart(false);
        task.addRunOnce(() -> BB1_Turret.pauseTurret(false));  // todo: see if this works well
        task.addRunOnce(BB1_Intake::intakeOff);
        task.addRunOnce(() -> smRelax.restartNoStop());
        task.addWaitFor(() -> smRelax.isDone());

        smIntakeAutoStop = new StateMachine("intakeAuto");
        task = smIntakeAutoStop;
        task.setGroups("intake");  // will be killed by
        task.setAutoRestart(false);
        task.addRunOnce(() -> {
            if (BB1_Intake.disableIntakeSensors) smIntakeAutoStop.end();
        });
        task.addWaitFor(() -> BB1_Intake.definitely3);
        task.addDelayOf(500);
//        task.addRunOnce(TB_Turret::indicateFullIntake);
        task.addRunOnce(smIntakeOff::restart);

        smUnpauseTurret = new StateMachine("unpauseTurret");
        task = smUnpauseTurret;
        task.setGroups("transfer");  // will be killed by
        task.setAutoRestart(false);
        task.addRunOnce(() -> {
            if (!BB1_Turret.turretPaused) smUnpauseTurret.end();
        });
        task.addRunOnce(() -> BB1_Turret.pauseTurret(false));
        task.addYield();  // this break should allow the turret to be repositioned
        task.addWaitFor(BB1_Turret.servoTurret::isDone);
        task.addDelayOf(250);  //doesn't seem to wait long enough

        smLaunch = new StateMachine("launch");
        task = smLaunch;
        task.setGroups("intake", "transfer", "spinner");  // will be killed by
        task.setAutoRestart(false);
        task.addRunOnce(smUnpauseTurret::restartNoStop);
        task.addRunOnce(BB1_Intake::intakeOff);
        task.addRunOnce(BB1_Intake::gateOpen);
        task.addWaitFor(() -> BB1_Intake.servoGate.isDone()); // && BB1_Intake.servoGateR.isDone());
        task.addWaitFor(smUnpauseTurret::isDone);
        task.addRunOnce(BB1_Intake::transferOn);
        // here we need a timer or sensor to determine when to turn this off
        task.addWaitFor(() -> BB1_Intake.probably0, 1700);
        task.addDelayOf(300);
        task.addRunOnce(BB1_Intake::transferOff);
//        task.addRunOnce(TB_Intake::intakeOff);  // do we want this on? off? whatever state it was?
        task.addRunOnce(BB1_Intake::gateClose);
//        task.addRunOnce(() -> smSpinDown.restartNoStop());  // 20260614 we haven't been using the spindown
        task.addRunOnce(smIntakeOn::restart);

        smRelax = new StateMachine("relax");   //now does the opposite?
        task = smRelax;
        task.setGroups("intake");  // will be killed by
        task.setAutoRestart(false);
        task.addRunOnce(BB1_Intake::intakeOff);
        task.addDelayOf(500);
        task.addRunOnce(() -> {
            BB1_Intake.motorIntake.setTargetPosition(BB1_Intake.motorIntake.getCurrentPosition()+ BB1_Intake.reverseTicks);
            BB1_Intake.motorTransfer.setTargetPosition(BB1_Intake.motorTransfer.getCurrentPosition()+ BB1_Intake.reverseTicks);
            BB1_Intake.motorIntake.setMode(DcMotorEx.RunMode.RUN_TO_POSITION);
            BB1_Intake.motorTransfer.setMode(DcMotorEx.RunMode.RUN_TO_POSITION);
            BB1_Intake.motorIntake.setPower(1);
            BB1_Intake.motorTransfer.setPower(1);
        });
        task.addDelayOf(2000);
        task.addRunOnce(BB1_Intake::transferOff);
        task.addRunOnce(BB1_Intake::intakeOff);

        smSpinDown = new StateMachine("spinDown");
        task = smSpinDown;
        task.setGroups("spinner");  // will be killed by
        task.setAutoRestart(false);
        task.addRunOnce(BB1_Turret::spinOff);
        task.addWaitFor(() -> BB1_Turret.getMotorSpinSpeed(BB1_Turret.motorSpin1) < BB1_Turret.spinnerIdleSpeed);
        task.addRunOnce(BB1_Turret::spinIdle);

        smShowAlliance = new StateMachine("showAlliance");
        task = smShowAlliance;
        task.setGroups("led");  // will be killed by
        task.setAutoRestart(true);
        task.setStopRunnable( () -> {
            BB1_Turret.servoLedTurret.setPosition(BB1_Misc.rgbIndicatorColor.Off.color);
            BB1_Turret.servoLedLL.setPosition(BB1_Misc.rgbIndicatorColor.Off.color);
        });
        task.addDelayOf(500);
        task.addWaitFor(() -> !smInitServos.isRunning());
        task.addRunOnce(() -> smShowAlliance.dub1 = BB1_Misc.isAllianceBlue() ?
                BB1_Misc.rgbIndicatorColor.Blue.color : BB1_Misc.rgbIndicatorColor.Red.color);
        task.addRunOnce(() -> BB1_Turret.servoLedTurret.setPosition(smShowAlliance.dub1));
        task.addDelayOf(500);
        task.addRunOnce(() -> BB1_Turret.servoLedLL.setPosition(smShowAlliance.dub1));
        task.addDelayOf(500);
        task.addRunOnce(() -> BB1_Turret.servoLedTurret.setPosition(BB1_Misc.rgbIndicatorColor.Off.color));
        task.addDelayOf(500);
        task.addRunOnce(() -> BB1_Turret.servoLedLL.setPosition(BB1_Misc.rgbIndicatorColor.Off.color));

        smInitServos = new StateMachine("initServos");
        task = smInitServos;
        task.setGroups("intake", "transfer");  // will be killed by
        task.setAutoRestart(false);
        task.addRunOnce(() -> {
            BB1_Intake.servoGate.setPosition(0.5);
//            BB1_Intake.servoGateR.setPosition(0.5);
//            BB1_Turret.servoHood.setPosition(0.5);
            BB1_Turret.servoTurret.setPosition(0.55);
//            BB1_Turret.servoTurretR.setPosition(0.55);
            BB1_Turret.servoLedTurret.setPosition(BB1_Misc.rgbIndicatorColor.Red.color);
            BB1_Turret.servoLedLL.setPosition(BB1_Misc.rgbIndicatorColor.Red.color);
        });
        task.addDelayOf(500);
        task.addRunOnce(() -> {
            BB1_Intake.gateOpen();
//            BB1_Turret.servoHood.setPosition(0.02);
            BB1_Turret.servoTurret.setPosition(0.45);
//            BB1_Turret.servoTurretR.setPosition(0.45);
            BB1_Turret.servoLedTurret.setPosition(BB1_Misc.rgbIndicatorColor.Green.color);
            BB1_Turret.servoLedLL.setPosition(BB1_Misc.rgbIndicatorColor.Green.color);
        });
        task.addDelayOf(500);
        task.addRunOnce(() -> {
            BB1_Intake.gateClose();
//            BB1_Turret.servoHood.setPosition(0.25);
            BB1_Turret.servoTurret.setPosition(0.5);
//            BB1_Turret.servoTurretR.setPosition(0.5);
            BB1_Turret.armTurret(false);
            BB1_Turret.servoLedTurret.setPosition(BB1_Misc.rgbIndicatorColor.Off.color);
            BB1_Turret.servoLedLL.setPosition(BB1_Misc.rgbIndicatorColor.Off.color);
        });
        task.addRunOnce(() -> {
            BB1_Turret.turretPosSetting[0] = BB1_Turret.servoTurret.getPosition();
//            BB1_Turret.turretRPosSetting[0] = BB1_Turret.servoTurretR.getPosition();
//            BB1_Turret.hoodPosSetting[0] = BB1_Turret.servoHood.getPosition();
            BB1_Turret.spinner1VelocitySetting[0] = 0;
            BB1_Turret.spinner2VelocitySetting[0] = 0;
            BB1_Turret.LEDSettingTurret[0] = 0;
        });
        task.addRunOnce(() -> BB1_Misc.servosInit = true);

    }
}
