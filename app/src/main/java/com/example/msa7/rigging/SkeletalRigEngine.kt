package com.example.msa7.rigging

import android.graphics.PointF
import com.example.msa7.core.BodyType
import com.example.msa7.core.BonePose
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Genuine 2D Forward Kinematics (FK) and 2-bone analytic Inverse Kinematics (IK)
 * skeletal rig solver. Independent of Jetpack Compose UI.
 */
object SkeletalRigEngine {

    data class RigJoints(
        val hip: PointF,
        val chest: PointF,
        val neck: PointF,
        val headCenter: PointF,
        val shoulderL: PointF,
        val elbowL: PointF,
        val handL: PointF,
        val shoulderR: PointF,
        val elbowR: PointF,
        val handR: PointF,
        val hipL: PointF,
        val kneeL: PointF,
        val footL: PointF,
        val hipR: PointF,
        val kneeR: PointF,
        val footR: PointF,
        val headRadius: Float,
        val torsoWidth: Float,
        val limbThickness: Float
    )

    private fun degToRad(deg: Float): Float = deg * (PI.toFloat() / 180f)

    private fun rotateOffset(origin: PointF, dx: Float, dy: Float, angleDeg: Float): PointF {
        val r = degToRad(angleDeg)
        val c = cos(r)
        val s = sin(r)
        return PointF(
            origin.x + dx * c - dy * s,
            origin.y + dx * s + dy * c
        )
    }

    /**
     * Solve full world-space bone hierarchy using Forward Kinematics.
     * Coordinates are relative to the character's ground origin [anchorX], [anchorY].
     */
    fun solveForwardKinematics(
        anchorX: Float,
        anchorY: Float,
        scale: Float,
        facingRight: Boolean,
        bodyType: BodyType,
        pose: BonePose
    ): RigJoints {
        val dir = if (facingRight) 1f else -1f
        val s = scale * bodyType.limbLength
        val torsoH = 74f * scale * bodyType.torsoHeight
        val torsoW = 46f * scale * bodyType.torsoWidth
        val headR = 30f * scale * bodyType.headScale
        val upperArmLen = 36f * s
        val forearmLen = 34f * s
        val thighLen = 40f * s
        val calfLen = 38f * s
        val limbThick = 15f * scale

        val hipBaseY = anchorY - (thighLen + calfLen) + pose.rootY * scale
        val hip = PointF(anchorX + pose.rootX * scale * dir, hipBaseY)

        val spineTotal = (pose.hipAngle + pose.spineAngle) * dir
        val chest = rotateOffset(hip, 0f, -torsoH, spineTotal)
        val neck = rotateOffset(chest, 0f, -12f * scale, spineTotal)
        val headAngleTotal = spineTotal + pose.headAngle * dir
        val headCenter = rotateOffset(neck, 0f, -headR * 0.92f, headAngleTotal)

        // Shoulders slightly offset from chest center for readable 2D silhouette
        val shOffsetX = torsoW * 0.42f * dir
        val shoulderL = rotateOffset(chest, -shOffsetX * 0.7f, 10f * scale, spineTotal)
        val shoulderR = rotateOffset(chest, shOffsetX * 0.7f, 10f * scale, spineTotal)

        // Arms (angles in degrees, 0 = straight down)
        val uaLAng = spineTotal + pose.upperArmL * dir
        val elbowL = rotateOffset(shoulderL, 0f, upperArmLen, uaLAng)
        val handL = rotateOffset(elbowL, 0f, forearmLen, uaLAng + pose.forearmL * dir)

        val uaRAng = spineTotal + pose.upperArmR * dir
        val elbowR = rotateOffset(shoulderR, 0f, upperArmLen, uaRAng)
        val handR = rotateOffset(elbowR, 0f, forearmLen, uaRAng + pose.forearmR * dir)

        // Hips & Legs
        val hipOffsetX = torsoW * 0.24f * dir
        val hipL = rotateOffset(hip, -hipOffsetX, 4f * scale, pose.hipAngle * dir)
        val hipR = rotateOffset(hip, hipOffsetX, 4f * scale, pose.hipAngle * dir)

        val thLAng = pose.hipAngle * dir + pose.thighL * dir
        val kneeL = rotateOffset(hipL, 0f, thighLen, thLAng)
        val footL = rotateOffset(kneeL, 0f, calfLen, thLAng + pose.calfL * dir)

        val thRAng = pose.hipAngle * dir + pose.thighR * dir
        val kneeR = rotateOffset(hipR, 0f, thighLen, thRAng)
        val footR = rotateOffset(kneeR, 0f, calfLen, thRAng + pose.calfR * dir)

        return RigJoints(
            hip = hip, chest = chest, neck = neck, headCenter = headCenter,
            shoulderL = shoulderL, elbowL = elbowL, handL = handL,
            shoulderR = shoulderR, elbowR = elbowR, handR = handR,
            hipL = hipL, kneeL = kneeL, footL = footL,
            hipR = hipR, kneeR = kneeR, footR = footR,
            headRadius = headR, torsoWidth = torsoW, limbThickness = limbThick
        )
    }

    /**
     * Analytic 2-bone Inverse Kinematics solver (e.g., dragging a character's hand or foot target).
     * Returns (upperBoneAngleDeg, lowerBoneAngleDeg) clamped to anatomically safe limits.
     */
    fun solveTwoBoneIk(
        rootX: Float,
        rootY: Float,
        targetX: Float,
        targetY: Float,
        len1: Float,
        len2: Float,
        bendPositive: Boolean = true
    ): Pair<Float, Float> {
        val dx = targetX - rootX
        val dy = targetY - rootY
        val dist = sqrt(dx * dx + dy * dy).coerceIn(absMin(len1 - len2) + 0.01f, len1 + len2 - 0.01f)
        val baseAngle = atan2(dx, dy) // 0 = straight down (+Y)
        val cosAngle1 = ((len1 * len1 + dist * dist - len2 * len2) / (2f * len1 * dist)).coerceIn(-1f, 1f)
        val cosAngle2 = ((len1 * len1 + len2 * len2 - dist * dist) / (2f * len1 * len2)).coerceIn(-1f, 1f)
        val a1 = acos(cosAngle1)
        val a2 = PI.toFloat() - acos(cosAngle2)
        val sign = if (bendPositive) 1f else -1f
        val upperDeg = ((baseAngle - sign * a1) * 180f / PI.toFloat()).coerceIn(-170f, 170f)
        val lowerDeg = ((sign * a2) * 180f / PI.toFloat()).coerceIn(-155f, 155f)
        return upperDeg to lowerDeg
    }

    private fun absMin(v: Float): Float = if (v < 0f) -v else v
}
