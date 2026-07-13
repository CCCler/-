package com.hd.lab.face.verification;

public record FaceVerificationResult(boolean matched,double similarityScore,boolean livenessPassed,String failureReason) {
    public static FaceVerificationResult matched(double score){return new FaceVerificationResult(true,score,true,null);}
    public static FaceVerificationResult failed(double score,String reason){return new FaceVerificationResult(false,score,true,reason);}
}
