package ledgerlens;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@EnableScheduling
public class LedgerLensApplication {

	public static void main(String[] args) {
		SpringApplication.run(LedgerLensApplication.class, args);
	}

}
