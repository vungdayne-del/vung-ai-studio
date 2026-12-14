package vn.vung.localbrain

import org.junit.Assert.assertFalse
import org.junit.Test

class ModelEngineTest {
    @Test fun noModelIsNeverReady() = assertFalse(NoModelEngine.isReady)
}
