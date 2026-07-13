package com.hd.lab.monitor.ai;
import org.junit.jupiter.api.Test;import java.math.BigDecimal;import java.util.List;import static org.junit.jupiter.api.Assertions.*;
class AiAlgorithmsTest{
 @Test void zScoreFlagsLargeDeviation(){var r=new AnomalyDetector().zScore(List.of(new BigDecimal("20"),new BigDecimal("21"),new BigDecimal("20"),new BigDecimal("21")),new BigDecimal("30"));assertEquals("CRITICAL",r.level());assertTrue(r.score().compareTo(BigDecimal.valueOf(3))>0);}
 @Test void movingAverageUsesLatestTwelveValues(){var p=new EnergyPredictor();assertEquals(new BigDecimal("2.5000"),p.movingAverage(List.of(BigDecimal.ONE,new BigDecimal("2"),new BigDecimal("3"),new BigDecimal("4"))));}
 @Test void failureProbabilityIsExplainableAndBounded(){var p=new HealthPredictor();var value=p.probability(2,3,7,0);assertEquals("HIGH",p.level(value));assertTrue(value.compareTo(BigDecimal.ONE)<=0);}
}
