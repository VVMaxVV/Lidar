import di.dataModule
import di.domainModule
import di.presenterModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import repository.LocationRepository
import ui.MainWindow

internal class StartupErrorTest {
    @Test
    fun `GIVEN a broken location file THEN the startup error names the file and the line`() {
        val broken = module {
            single<LocationRepository> { throw IllegalArgumentException("third.txt:3: wrong number 'x'") }
        }
        val koin = koinApplication { modules(dataModule(), domainModule(), presenterModule(), broken) }.koin

        val error = assertThrows(Exception::class.java) { koin.get<MainWindow>() }

        assertEquals("third.txt:3: wrong number 'x'", rootMessage(error))
    }

    @Test
    fun `GIVEN a failure without a message THEN its type is named`() {
        val error = RuntimeException("wrapper", IllegalStateException())

        assertEquals("java.lang.IllegalStateException", rootMessage(error))
    }
}
