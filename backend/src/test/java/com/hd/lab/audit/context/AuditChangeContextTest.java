package com.hd.lab.audit.context;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AuditChangeContextTest {
    @Test void takesSortedBeforeAfterSummaryAndClearsThreadState(){AuditChangeContext.set(List.of("b","a"),List.of("c","a"));String summary=AuditChangeContext.take();assertEquals("{\"before\":[\"a\",\"b\"],\"after\":[\"a\",\"c\"]}",summary);assertNull(AuditChangeContext.take());}
}
