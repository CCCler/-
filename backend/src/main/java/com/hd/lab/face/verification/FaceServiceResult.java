package com.hd.lab.face.verification;

import java.util.List;

public record FaceServiceResult(int detectedFaceCount,boolean qualityPassed,Double similarityScore,boolean matched,
                                boolean livenessPassed,String failureReason,List<Double> embedding,String modelName,String modelVersion) {}
