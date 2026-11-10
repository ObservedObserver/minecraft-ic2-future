package dev.ic2.infrastructure.quarry.client;
final class QuarryTransforms {
 static double[] get(String part) { return switch(part) {
 case "miner" -> new double[]{0.7,0.0,0.4375,0.006249999999999978};
 case "rail" -> new double[]{0.875,0.0,0.21875,0.0};
 case "beam" -> new double[]{0.875,0.0,0.21875,0.0};
 case "drive" -> new double[]{0.7777777777777778,0.0,0.5,0.140625};
 case "saddle" -> new double[]{0.875,-0.015625,0.25,0.0};
 case "controller" -> new double[]{0.7,-0.03125,0.625,-0.03125};
 case "end" -> new double[]{1.4,0.0625,0.25,0.0};
 case "mount" -> new double[]{0.2413793103448276,0.0,0.0625,0.0};
 case "water" -> new double[]{0.7777777777777778,0.0,0.28125,0.0};
 case "cooling" -> new double[]{0.7777777777777778,0.0,0.375,0.0};
 default -> throw new IllegalArgumentException(part);
 }; }
}
