import com.example.sharewave.db.DatabaseProvider
import com.example.sharewave.repo.ExposedBookingRepository
import com.example.sharewave.repo.ExposedCommentRepository
import com.example.sharewave.repo.ExposedItemRepository
import com.example.sharewave.repo.ExposedItemRequestRepository
import com.example.sharewave.repo.ExposedUserRepository
import com.example.sharewave.service.BookingService
import com.example.sharewave.service.ClockProvider
import com.example.sharewave.service.CommentService
import com.example.sharewave.service.ItemRequestService
import com.example.sharewave.service.ItemService
import com.example.sharewave.service.UserService
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.jupiter.api.BeforeEach
import org.slf4j.LoggerFactory
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.containers.output.Slf4jLogConsumer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneOffset

@Testcontainers
abstract class BaseDatabaseTest {

    companion object {
        private val log = LoggerFactory.getLogger(BaseDatabaseTest::class.java)

        @Container
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:16")
            .withDatabaseName("test_sharewave")
            .withUsername("test_user")
            .withPassword("test_password")
            .withLogConsumer(Slf4jLogConsumer(log))
            .apply {
                withCreateContainerCmdModifier { cmd ->
                    cmd.withHostConfig(
                        cmd.hostConfig
                            ?.withMemory(512 * 1024 * 1024L)
                            ?.withCpuCount(2)
                    )
                }
            }
    }

    protected lateinit var db: DatabaseProvider
    protected lateinit var userService: UserService
    protected lateinit var itemService: ItemService
    protected lateinit var bookingService: BookingService
    protected lateinit var commentService: CommentService
    protected lateinit var itemRequestService: ItemRequestService
    protected lateinit var items: ExposedItemRepository

    protected fun fixedClock(at: LocalDateTime): ClockProvider =
        ClockProvider { Clock.fixed(at.toInstant(ZoneOffset.UTC), ZoneOffset.UTC) }

    @BeforeEach
    open fun setUp() {
        log.info("Setting up test database...")
        db = DatabaseProvider(postgres.jdbcUrl, postgres.username, postgres.password)
        db.migrate()

        transaction {
            exec("TRUNCATE TABLE bookings, comments, items, item_requests, users CASCADE")
        }

        val users = ExposedUserRepository()
        val bookings = ExposedBookingRepository()
        val comments = ExposedCommentRepository()
        val requests = ExposedItemRequestRepository()
        val clock = fixedClock(LocalDateTime.of(2026, 2, 8, 10, 0))
        items = ExposedItemRepository()
        userService = UserService(db, users)
        itemService = ItemService(db, users, items, requests)
        userService = UserService(db, users)
        itemService = ItemService(db, users, items, requests)
        bookingService = BookingService(db, users, items, bookings, clock)
        commentService = CommentService(db, users, items, bookings, comments, clock)
        itemRequestService = ItemRequestService(db, users, requests, clock)
        log.info("Test setup completed")
    }
}
