package org.firstinspires.ftc.teamcode.RobotParts.BuzzBot1;

import org.firstinspires.ftc.teamcode.RobotParts.Common.AutoDrive;
import org.firstinspires.ftc.teamcode.RobotParts.Common.Parts;
import org.firstinspires.ftc.teamcode.Tools.DataTypes.DriveData;

public class AutoDriveBB1 extends AutoDrive {
   public AutoDriveBB1(Parts parts) {
      super(parts);
   }

   @Override
   public void extra() {
      if (BB1_Misc.useLedLightShow) {
//         BB1_WFLED.driveData = new DriveData(powerTranslate, powerRotate, navAngle);
      }
   }
}