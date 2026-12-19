package jumpman;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;

import static jumpman.PixelArt.BLACK;
import static jumpman.PixelArt.BRIGHT;
import static jumpman.PixelArt.DIM;
import static jumpman.PixelArt.MID;
import static jumpman.PixelArt.SHADOW;
import static jumpman.PixelArt.WHITE;

final class SkuppsCinemaArt {
    private static final int SOLE_BOTTOM = 4;

    enum Face { BORED, ALARMED, DAZED, SMUG }

    record Point(double x, double y) {
        Point toward(Point target, double amount) {
            return new Point(x + (target.x - x) * amount, y + (target.y - y) * amount);
        }
    }

    // Positions are relative to the hips, so feet and hands can move independently of the face.
    record Pose(Point leftHand, Point rightHand, Point leftFoot, Point rightFoot, double headTilt) {
        Pose toward(Pose target, double amount) {
            return new Pose(leftHand.toward(target.leftHand, amount), rightHand.toward(target.rightHand, amount),
                    leftFoot.toward(target.leftFoot, amount), rightFoot.toward(target.rightFoot, amount),
                    headTilt + (target.headTilt - headTilt) * amount);
        }
    }

    static final Pose REST = new Pose(new Point(-14, -2), new Point(15, -5),
            new Point(-11, 17), new Point(13, 17), -0.07);
    static final Pose BRACE = new Pose(new Point(-30, -10), new Point(28, -28),
            new Point(-25, 16), new Point(19, 16), 0.21);
    static final Pose AIRBORNE = new Pose(new Point(-32, -25), new Point(23, -38),
            new Point(-23, 12), new Point(16, 20), -0.13);
    static final Pose CROUCH = new Pose(new Point(-21, 7), new Point(23, 8),
            new Point(-20, 9), new Point(16, 9), 0.19);
    static final Pose SMIRK = new Pose(new Point(-11, -3), new Point(32, -25),
            new Point(-13, 17), new Point(11, 17), -0.12);

    private SkuppsCinemaArt() {}

    static double hipYOnFloor(Pose pose, double scale, double floor) {
        return floor - scale * (Math.max(pose.leftFoot().y(), pose.rightFoot().y()) + SOLE_BOTTOM);
    }

    static void draw(Graphics2D g, double x, double y, double scale, double turn, double light,
                     Pose pose, Face expression, boolean blink) {
        Graphics2D actor = (Graphics2D) g.create();
        actor.translate(x, y);
        actor.rotate(turn);
        actor.scale(scale, scale);

        leg(actor, 7, pose.rightFoot(), false);
        leg(actor, -7, pose.leftFoot(), true);
        arm(actor, 10, pose.rightHand(), false, expression == Face.SMUG);
        outlined(actor, polygon(-10, -22, 10, -22, 16, -12, 14, 2, 8, 6, -10, 5, -17, -2, -15, -16), DIM);
        stroke(actor, polygon(-12, -9, -5, -5, 6, -4, 10, -8), MID, 1.4f);
        stroke(actor, new QuadCurve2D.Double(-11, 1, 0, 6, 12, 1), SHADOW, 1.8f);
        if (light > 0) {
            stroke(actor, new QuadCurve2D.Double(10, -20, 18, -12, 14, 0), light > 0.6 ? BRIGHT : MID, 1.5f);
        }
        arm(actor, -11, pose.leftHand(), true, false);

        actor.translate(3, -23);
        actor.rotate(pose.headTilt());
        head(actor, expression, blink, light);
        actor.dispose();
    }

    private static void leg(Graphics2D g, int hip, Point foot, boolean front) {
        Path2D leg = new Path2D.Double();
        leg.moveTo(hip, 1);
        leg.lineTo((hip + foot.x()) / 2 + 3, foot.y() * 0.55);
        leg.lineTo(foot.x(), foot.y());
        pencil(g, leg, front ? MID : DIM, 8);

        Graphics2D shoe = (Graphics2D) g.create();
        shoe.translate(foot.x(), foot.y());
        outlined(shoe, polygon(-6, -5, 2, -5, 5, -2, 11, 0, 11, SOLE_BOTTOM, -7, SOLE_BOTTOM, -8, 0),
                front ? BRIGHT : MID);
        stroke(shoe, new QuadCurve2D.Double(-6, 2, 1, 4, 9, 2), front ? WHITE : BRIGHT, 1.3f);
        stroke(shoe, new QuadCurve2D.Double(0, -3, 3, -2, 5, -1), DIM, 1.4f);
        shoe.dispose();
    }

    private static void arm(Graphics2D g, int shoulder, Point hand, boolean front, boolean thumb) {
        Path2D sleeve = new Path2D.Double();
        sleeve.moveTo(shoulder, -16);
        sleeve.quadTo((shoulder + hand.x()) * 0.5 + (front ? -7 : 6), hand.y() + 8, hand.x(), hand.y());
        pencil(g, sleeve, front ? DIM : MID, 8);
        Graphics2D glove = (Graphics2D) g.create();
        glove.translate(hand.x(), hand.y());
        Shape palm = thumb
                ? polygon(-5, 4, -7, -1, -6, -4, -3, -6, -3, -11, 0, -12, 2, -9, 2, -4, 7, -4, 8, -1, 5, 5)
                : new Ellipse2D.Double(-6, -4, 12, 9);
        outlined(glove, palm, front || thumb ? WHITE : BRIGHT);
        stroke(glove, new QuadCurve2D.Double(0, -1, 2, 1, 4, 0), MID, 1);
        glove.dispose();
    }

    private static void head(Graphics2D g, Face face, boolean blink, double light) {
        Path2D skull = new Path2D.Double();
        skull.moveTo(-22, -9);
        skull.curveTo(-13, -22, 11, -24, 21, -13);
        skull.curveTo(25, -9, 24, -4, 27, -2);
        skull.lineTo(31, 0);
        skull.quadTo(31, 4, 25, 5);
        skull.curveTo(25, 14, 14, 21, 1, 19);
        skull.curveTo(-15, 18, -25, 8, -22, -9);
        skull.closePath();
        outlined(g, skull, BRIGHT);
        stroke(g, new QuadCurve2D.Double(-13, 10, -2, 20, 16, 13), MID, 2.4f);
        outlined(g, new Ellipse2D.Double(-26, -6, 14, 16), BRIGHT);
        stroke(g, new QuadCurve2D.Double(-21, -1, -14, -2, -17, 5), DIM, 1.6f);
        if (light > 0.25) {
            stroke(g, new QuadCurve2D.Double(22, -9, 26, -3, 30, 0), WHITE, 1.6f);
        }
        eyes(g, face, blink);
        switch (face) {
            case BORED -> stroke(g, new QuadCurve2D.Double(4, 11, 12, 8, 20, 10), BLACK, 2);
            case ALARMED -> outlined(g, new Ellipse2D.Double(9, 7, 10, 8), SHADOW);
            case DAZED -> stroke(g, new QuadCurve2D.Double(3, 12, 11, 6, 18, 12), BLACK, 2);
            case SMUG -> stroke(g, new QuadCurve2D.Double(1, 9, 11, 17, 21, 8), BLACK, 2.2f);
        }
        hat(g, light);
    }

    private static void eyes(Graphics2D g, Face face, boolean blink) {
        boolean wide = face == Face.ALARMED && !blink;
        int top = wide ? -13 : -8;
        int height = wide ? 17 : 12;
        for (int x : new int[]{-11, 9}) {
            if (blink) {
                stroke(g, new QuadCurve2D.Double(x, -3, x + 7, 1, x + 13, -4), BLACK, 2);
            } else {
                outlined(g, new Ellipse2D.Double(x, top, 15, height), WHITE);
                Shape pupil = new Ellipse2D.Double(x + (wide ? 8 : 9), -5, 5, wide ? 6 : 7);
                g.setColor(BLACK);
                g.fill(pupil);
                if (!wide) {
                    stroke(g, new QuadCurve2D.Double(x, -7, x + 7, -5, x + 14, -8), BLACK, 3.2f);
                }
            }
        }
    }

    private static void hat(Graphics2D g, double light) {
        Path2D dome = new Path2D.Double();
        dome.moveTo(-24, -11);
        dome.curveTo(-24, -28, -13, -39, 2, -40);
        dome.curveTo(15, -40, 26, -27, 24, -16);
        dome.quadTo(3, -20, -24, -11);
        dome.closePath();
        outlined(g, dome, MID);
        g.setColor(BRIGHT);
        g.fill(polygon(-21, -18, -18, -28, -10, -35, 1, -38, -3, -26, -6, -19));
        stroke(g, new QuadCurve2D.Double(-13, -32, -17, -26, -17, -18), DIM, 1.6f);
        stroke(g, new QuadCurve2D.Double(-4, -37, -8, -28, -7, -20), DIM, 1.6f);
        stroke(g, new QuadCurve2D.Double(4, -37, 8, -31, 7, -21), DIM, 1.6f);
        stroke(g, new QuadCurve2D.Double(13, -34, 18, -28, 19, -20), DIM, 1.6f);
        Path2D band = new Path2D.Double();
        band.moveTo(-25, -18);
        band.quadTo(-3, -28, 24, -23);
        band.quadTo(28, -21, 26, -14);
        band.quadTo(0, -19, -23, -9);
        band.quadTo(-27, -12, -25, -18);
        band.closePath();
        outlined(g, band, BRIGHT);
        stroke(g, new QuadCurve2D.Double(-22, -17, -3, -25, 23, -21), WHITE, 1.5f);
        int[] stitchY = {-17, -19, -20, -20, -19};
        for (int i = 0; i < stitchY.length; i++) {
            g.setColor(DIM);
            g.fillOval(-19 + i * 9, stitchY[i], 3, 3);
        }
        if (light > 0.55) {
            stroke(g, new QuadCurve2D.Double(18, -30, 22, -25, 23, -21), WHITE, 1.6f);
        }
    }

    private static Path2D polygon(double... points) {
        Path2D path = new Path2D.Double();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) {
            path.lineTo(points[i], points[i + 1]);
        }
        path.closePath();
        return path;
    }

    private static void outlined(Graphics2D g, Shape shape, Color color) {
        g.setColor(color);
        g.fill(shape);
        stroke(g, shape, BLACK, 2.3f);
    }

    private static void pencil(Graphics2D g, Shape shape, Color color, float width) {
        stroke(g, shape, BLACK, width + 3);
        stroke(g, shape, color, width);
    }

    private static void stroke(Graphics2D g, Shape shape, Color color, float width) {
        g.setColor(color);
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }
}
