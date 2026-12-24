package org.firstinspires.ftc.teamcode.RobotParts.BuzzBot1;

import android.annotation.SuppressLint;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.PIDCoefficients;

import org.firstinspires.ftc.robotcore.external.JavaUtil;
import org.firstinspires.ftc.teamcode.RobotParts.Common.ButtonMgr;
import org.firstinspires.ftc.teamcode.RobotParts.Common.NeoMatrix;
import org.firstinspires.ftc.teamcode.RobotParts.Common.Parts;
import org.firstinspires.ftc.teamcode.RobotParts.Common.Position.EncoderTracker;
import org.firstinspires.ftc.teamcode.RobotParts.Common.Position.ImuMgr;
import org.firstinspires.ftc.teamcode.RobotParts.Common.Position.Odometry;
import org.firstinspires.ftc.teamcode.RobotParts.Common.Position.PositionMgr;
import org.firstinspires.ftc.teamcode.RobotParts.Common.Position.Slamra;
import org.firstinspires.ftc.teamcode.RobotParts.Common.StateMachine;
import org.firstinspires.ftc.teamcode.RobotParts.Common.TelemetryMgr;
import org.firstinspires.ftc.teamcode.Tools.DataTypes.Position;
import org.firstinspires.ftc.teamcode.Tools.Functions;
import org.firstinspires.ftc.teamcode.Tools.i2c.AdafruitNeoDriver;

public class PartsBB1 extends Parts {
    public PartsBB1(LinearOpMode opMode) {
        super(opMode);
    }

    @Override
    public void setup(){
        // We do this after the construct because we may want to adjust some settings before creating all the sub-parts
        if (isSetup) {
            //throw new RuntimeException("Parts can only be setup once");
            return;
        }
        useRobotV2 = true;
        isSetup = true;
        pinpointRobotOffset = new Position(-86,-118,0);  // 14273 new chassis measured

//        pinpointRobotOffset = new Position(-56.0,52.0,0);  // In mm, Refer to User Guide, Y offset of X, X offset of Y, R will be ignored
//        odoRobotOffset = new Position (2.25,0,0);  // if this is inherent to the robot, should it be in PartsDS?
//        slamraRobotOffset = new Position(-8,-0.75,0); //new Position(-8,-1,0);

        robotV2 = new RobotBB1(this);
        buttonMgr = new ButtonMgr(opMode);
        controls = new ControlsBB1(this);
        drivetrain = new DrivetrainBB1(this);

        if (useIMU) imuMgr = new ImuMgr(this);
        positionMgr = new PositionMgr(this);
        autoDrive = new AutoDriveBB1(this);
        userDrive = new UserDriveBB1(this);
        BB1_Intake.setup(this);
        BB1_Turret.setup(this);
        BB1_Misc.setup(this);
        BB1_Tasks.setup(this);
        BB1_TasksAuto.setup(this);
        BB1_TasksAutoFar.setup(this);
//        BB1_WFLED.setup(this);

//        sb_Auto = new SB_Auto(this);

        if (useODO) {
            odometry = new Odometry(this);
            odometry.odoFieldStart = decideStartPosition(false); //fieldStartPosition;
            odometry.odoRobotOffset = odoRobotOffset;
        }
        if (usePinpoint) {
            pinpoint = new PinpointBB1(this);
            pinpoint.pinpointFieldStart = decideStartPosition(true); //fieldStartPosition;
            pinpoint.pinpointRobotOffset = pinpointRobotOffset;  // Rotation will be ignored
        }
        if (useSlamra) {
            slamra = new Slamra(this);
            slamra.slamraFieldStart = decideStartPosition(false); //fieldStartPosition;
            slamra.slamraRobotOffset = slamraRobotOffset;
        }
        if (useEncoderTracker) {
            encoderTracker = new EncoderTracker(this);
//            encoderTracker.encoderRobotPosition = fieldStartPosition.clone();  // this is going to be updated so must be a clone, not a direct reference
//            encoderTracker.encoderRobotPositionAbsolute = fieldStartPosition.clone();  // as above
            encoderTracker.encoderRobotPosition = decideStartPosition(false).clone();
            encoderTracker.encoderRobotPositionAbsolute = decideStartPosition(false).clone();
        }

        if (useNeoMatrix) neo = new NeoMatrix(opMode, "neo", 8, 8, AdafruitNeoDriver.ColorOrder.GRB);  //RGB for fairy string

        if (useLimeLight) BB1_LL.setup(this);

        drivetrain.accelControl = true;  //!!!!!!!!!! todo: remove this if drivers don't like
        drivetrain.accelControlRamp = 125; //250;
        drivetrain.minimizeCycleTime = false;
        userDrive.useHeadingHold = false;
        userDrive.useHoldPosition = false;
        // modify the following defaults to work with turretbot (P should probably be lower)
        autoDrive.PIDmovement = new PIDCoefficients(0.03,0.0012,0.006); //.12 0 .035  0.06
        autoDrive.PIDrotate = new PIDCoefficients(0.026,0.01,0.00025);  // .03 0 0   0.026
        StateMachine.reset();
    }

    Position decideStartPosition(boolean pinpoint) {
        Position startPos;
        if (BB1_Misc.isAuto()) startPos=fieldStartPosition;         // all autonomous starts need position set
        else if (BB1_Misc.noPosition) startPos=fieldStartPosition;  // if position not set yet in teleop
        //if (pinpoint) startPos=
        else startPos = BB1_Misc.currentPosition;                   // use the stored position (assuming the robot has not moved)
        return startPos;
    }

    @Override
    public void preInit() {
        robotV2.initialize();
        if (useIMU) imuMgr.initialize();
        if (usePinpoint) {
            pinpoint.initialize();  // reset was removed from init; only do it in auto (or if no position)
            if (BB1_Misc.isAuto() || BB1_Misc.noPosition) {
                pinpoint.reset();
                opMode.sleep(500);
                pinpoint.preInit();   // this sets the position
//                TB_Misc.noPosition = false;
            }
        }
        positionMgr.initialize();
        if (useSlamra) slamra.initialize();
        if (useLimeLight) BB1_LL.initialize();
//        BB1_Intake.initialize();
//        BB1_Turret.initialize();
        BB1_Tasks.initialize();
//        TB_TasksAuto.initialize();  // moved to pre-run
          // init servos here only in autonomous; in teleop, no movement is permitted
          // (and they should have already been init in autonomous anyway)
        if (BB1_Misc.isAuto()) BB1_Tasks.smInitServos.restart();
        BB1_Tasks.smShowAlliance.restart();
        BB1_Misc.noPosition = false;   // todo: REVISIT THIS LAST MINUTE HACK =============================
//        BB1_WFLED.initialize();
    }

    @Override
    public void initLoop() {
        buttonMgr.initLoop();
        if (useIMU) imuMgr.initLoop();
        if (usePinpoint) pinpoint.initLoop();
        if (useSlamra) slamra.initLoop();
        if (useLimeLight) BB1_LL.initLoop();
        positionMgr.initLoop();
        StateMachine.runLoop();  // so the servos can init in Auto
        StateMachine.addTelemetry();
        TelemetryMgr.Update();
    }

    @Override
    public void preRun() {
        BB1_Tasks.smShowAlliance.stop();
        if (BB1_Misc.isAuto()) {    // done here so changes made in initLoop are reflected
            BB1_TasksAuto.initialize();
            BB1_TasksAutoFar.initialize();
//            if (!TB_Misc.isAutoNear()) TB_TasksAutoFar.initialize();

        }
        drivetrain.initialize();
        if (useIMU) imuMgr.preRun();
        if (usePinpoint && BB1_Misc.isAuto()) pinpoint.preRun(); // this sets the position (again)
        if (useODO) odometry.initialize();
        userDrive.initialize();
        autoDrive.initialize();
        if (useODO) odometry.runLoop();  // get some things squared away before the regular runLoops start
        autoDrive.runLoop();
        if (useSlamra) slamra.preRun();
        if (useLimeLight) BB1_LL.preRun();
        if (useEncoderTracker) encoderTracker.preRun();
        if (BB1_Misc.isTeleOp() && !BB1_Misc.servosInit) BB1_Tasks.smInitServos.restart();
//        BB1_WFLED.preRun();
    }

    @Override
    public void runLoop() {
        addTelemetryLoopStart();

        robotV2.runLoop();
        buttonMgr.runLoop();
        if (useIMU) imuMgr.runLoop();
        if (useEncoderTracker) encoderTracker.runLoop();
        if (usePinpoint) pinpoint.runLoop();
        if (useSlamra) slamra.runLoop();
        if (useODO) odometry.runLoop();   // run odometry after IMU and slamra so it has up to date headings available
        if (useLimeLight) BB1_LL.runLoop();
        positionMgr.runLoop();
        controls.runLoop();
        userDrive.runLoop();
        autoDrive.runLoop();
        drivetrain.runLoop();
//        BB1_Intake.runLoop();
//        BB1_Turret.runLoop();
        StateMachine.runLoop();

        addTelemetryLoopEnd();
        StateMachine.addTelemetry();
        TelemetryMgr.Update();
        BB1_Misc.currentPosition = positionMgr.robotPosition;
//        BB1_WFLED.runLoop();
    }

    @Override
    public void autoRunLoop() {
        if (!opMode.opModeIsActive()) return;
        addTelemetryLoopStart();

        robotV2.runLoop();
        buttonMgr.runLoop();
        if (useIMU) imuMgr.runLoop();
        if (useEncoderTracker) encoderTracker.runLoop();
        if (usePinpoint) pinpoint.runLoop();
        if (useSlamra) slamra.runLoop();
        if (useODO) odometry.runLoop();   // run odometry after IMU and slamra so it has up to date headings available
        if (useLimeLight) BB1_LL.runLoop();
        positionMgr.runLoop();
        controls.runLoop();  // todo: comment this out?
//        userDrive.runLoop();
        autoDrive.runLoop();
        autoDrive.extra();  // for the LED show
        drivetrain.runLoop();
//        BB1_Intake.runLoop();
//        BB1_Turret.runLoop();
        StateMachine.runLoop();

        addTelemetryLoopEnd();
        StateMachine.addTelemetry();
        TelemetryMgr.Update();
        BB1_Misc.currentPosition = positionMgr.robotPosition;
//        BB1_WFLED.runLoop();
    }

    @Override
    public void stop() {
        if (useSlamra) slamra.stop();
        drivetrain.stop();
        if (useLimeLight) BB1_LL.stop();
    }

    private void addTelemetryLoopStart() {
        TelemetryMgr.message(TelemetryMgr.Category.BASIC, "Loop time (ms)", JavaUtil.formatNumber(Functions.calculateLoopTime(), 0));
        TelemetryMgr.message(TelemetryMgr.Category.BASIC, "IMU raw heading", useIMU ? JavaUtil.formatNumber(imuMgr.returnImuHeadingRaw(),2) : "(not used)");
        if (useODO) odometry.addTeleOpTelemetry();
    }

    @SuppressLint("DefaultLocale")
    private void addTelemetryLoopEnd() {
        TelemetryMgr.message(TelemetryMgr.Category.CONTROLS, "speed ", JavaUtil.formatNumber(controls.driveData.driveSpeed, 2));
        TelemetryMgr.message(TelemetryMgr.Category.CONTROLS, "angle ", JavaUtil.formatNumber(controls.driveData.driveAngle, 2));
        TelemetryMgr.message(TelemetryMgr.Category.CONTROLS, "rotate", JavaUtil.formatNumber(controls.driveData.rotate, 2));
        TelemetryMgr.message(TelemetryMgr.Category.USERDRIVE, "storedHeading", JavaUtil.formatNumber(userDrive.storedHeading, 2));
        TelemetryMgr.message(TelemetryMgr.Category.USERDRIVE, "deltaHeading", JavaUtil.formatNumber(userDrive.deltaHeading, 2));
        TelemetryMgr.message(TelemetryMgr.Category.IMU, "IMU-Modified", useIMU ? JavaUtil.formatNumber(imuMgr.returnImuRobotHeading(),2) : "(not used)");
    }
}
