package es.urjc.kombo.e2e;

import static io.restassured.RestAssured.given;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.extension.TestWatcher;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

// Common setup of the Selenium tests: headless Chrome with a fixed window size
abstract class E2ETestSupport {

    protected static final String BASE_URL = System.getProperty("e2e.baseUrl", "http://localhost:5173");
    // Mailpit, the SMTP server of the Compose files
    private static final String MAIL_URL = System.getProperty("e2e.mailUrl", "http://localhost:8025");

    private static final Path FAILURES_FOLDER = Path.of("target", "e2e-failures");

    protected WebDriver driver;
    protected WebDriverWait wait;

    // When a test fails, a screenshot and the HTML of the page are saved in target/e2e-failures
    // (CI uploads them as an artifact), before the browser is closed
    @RegisterExtension
    final TestWatcher saveFailures = new TestWatcher() {
        @Override
        public void testFailed(ExtensionContext context, Throwable cause) {
            saveFailure(context.getRequiredTestClass().getSimpleName() + "-" + context.getRequiredTestMethod().getName());
        }

        @Override
        public void testSuccessful(ExtensionContext context) {
            quitBrowser();
        }

        @Override
        public void testAborted(ExtensionContext context, Throwable cause) {
            quitBrowser();
        }
    };

    @BeforeEach
    void startBrowser() {
        ChromeOptions options = new ChromeOptions();
        // Fixed size so the layout (and the position of the elements) is the same in every machine
        options.addArguments("--headless=new", "--window-size=1280,900");
        // The application uses a self-signed certificate when it is served over HTTPS (Docker)
        options.setAcceptInsecureCerts(true);
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    // Waits until the SMTP server has the welcome email of a new user, received only once
    protected void waitForWelcomeEmail(String email) {
        wait.withMessage("The welcome email has not arrived").until(browser -> welcomeEmailsOf(email) == 1);
    }

    private static int welcomeEmailsOf(String email) {
        return given().queryParam("query", "to:" + email + " subject:\"Te damos la bienvenida a Kombo\"")
                .when().get(MAIL_URL + "/api/v1/search")
                .then().statusCode(200)
                .extract().path("messages_count");
    }

    // The browser is closed by the watcher (not in @AfterEach) because JUnit calls the watcher after
    // @AfterEach, and the screenshot of a failure needs the browser open
    private void quitBrowser() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }

    private void saveFailure(String name) {
        if (driver == null) {
            return;
        }
        try {
            Files.createDirectories(FAILURES_FOLDER);
            Files.write(FAILURES_FOLDER.resolve(name + ".png"), ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
            Files.writeString(FAILURES_FOLDER.resolve(name + ".html"), driver.getPageSource(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException exception) {
            // Saving the evidence must never hide the real failure of the test
        } finally {
            quitBrowser();
        }
    }

    // Bootstrap enables "scroll-behavior: smooth": when WebDriver scrolls to an element before clicking it,
    // the page is still moving and the click lands on another element (ElementClickInterceptedException).
    // The element is first scrolled into view without animation, and then clicked.
    protected void click(By locator) {
        WebElement element = wait.until(ExpectedConditions.elementToBeClickable(locator));
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', behavior: 'instant'});", element);
        wait.until(ExpectedConditions.elementToBeClickable(element)).click();
    }

    // Clicks a button of the sticky navigation bar with JavaScript (element.click()), which runs the same React
    // handler as a user click. In the headless Chrome of the GitHub runners neither the simulated mouse clicks nor
    // the keyboard reached the buttons of that bar (no error, no effect), so this click does not depend on the
    // coordinates of the bar or on the keyboard focus of the runner.
    protected void clickInNavbar(By locator) {
        WebElement element = wait.until(ExpectedConditions.elementToBeClickable(locator));
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
    }

    // Waits until a user is logged in: the bar shows the button of their menu
    protected void waitForSession() {
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("user-menu")));
    }

    // Opens the menu of the user (role, email, Mi perfil and Cerrar sesión)
    protected void openUserMenu() {
        clickInNavbar(By.id("user-menu"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".nav-user-card")));
    }

    // Logs out with the menu of the user
    protected void logOut() {
        openUserMenu();
        clickInNavbar(By.xpath("//nav//button[normalize-space() = 'Cerrar sesión']"));
    }

    // Logs in with the log in form (the page also has the sign up form)
    protected void logIn(String email, String password) {
        driver.get(BASE_URL + "/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("login-email"))).sendKeys(email);
        driver.findElement(By.id("login-password")).sendKeys(password);
        click(By.cssSelector("form[aria-labelledby='login-title'] button[type='submit']"));
    }

    // Signs up a new customer called Ana with the sign up form and returns their email, unique in every run so the
    // tests can be repeated against the same database. The application logs in with the new account.
    protected String signUpNewCustomer(String prefix, String password) {
        String email = prefix + "-" + System.currentTimeMillis() + "@example.com";
        driver.get(BASE_URL + "/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("sign-up-name"))).sendKeys("Ana");
        driver.findElement(By.id("sign-up-email")).sendKeys(email);
        driver.findElement(By.id("sign-up-password")).sendKeys(password);
        driver.findElement(By.id("sign-up-repeat-password")).sendKeys(password);
        click(By.xpath("//button[normalize-space()='Crear cuenta']"));
        waitForSession();
        return email;
    }
}
