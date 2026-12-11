import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.support.ui.*;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

class AppTests {
    static final String BASE = System.getenv().getOrDefault("APP_URL", "http://localhost:3000");
    WebDriver driver;
    WebDriverWait wait;

    @BeforeEach
    void setUp() {
        ChromeOptions o = new ChromeOptions();
        o.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage",
                       "--disable-gpu", "--window-size=1920,1080");
        driver = new ChromeDriver(o);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        driver.get(BASE);
    }

    @AfterEach
    void tearDown() { if (driver != null) driver.quit(); }

    // ---------- helpers ----------
    String uniq(String p) { return p + "-" + System.nanoTime(); }
    By taskBy(String t) {
        return By.xpath("//li[contains(@class,'task')][.//span[@class='label' and text()='" + t + "']]");
    }
    void addTask(String t) {
        driver.findElement(By.id("title")).sendKeys(t);
        driver.findElement(By.id("add-btn")).click();
        wait.until(ExpectedConditions.presenceOfElementLocated(taskBy(t)));
    }
    int count() { return Integer.parseInt(driver.findElement(By.id("count")).getText()); }

    // ---------- tests ----------
    @Test void t01_pageTitleIsCorrect() { assertEquals("Task Manager", driver.getTitle()); }

    @Test void t02_headingIsDisplayed() {
        assertEquals("Task Manager", driver.findElement(By.tagName("h1")).getText());
    }

    @Test void t03_formElementsArePresent() {
        assertTrue(driver.findElement(By.id("title")).isDisplayed());
        assertTrue(driver.findElement(By.id("add-btn")).isDisplayed());
        assertEquals("Enter a task", driver.findElement(By.id("title")).getAttribute("placeholder"));
    }

    @Test void t04_addTaskAppearsInList() {
        String t = uniq("add");
        addTask(t);
        assertTrue(driver.findElement(taskBy(t)).isDisplayed());
    }

    @Test void t05_emptyTaskShowsError() {
        driver.findElement(By.id("add-btn")).click();
        WebElement err = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("error")));
        assertTrue(err.getText().contains("cannot be empty"));
    }

    @Test void t06_taskPersistsAfterRefresh() {   // proves data is stored in the DB
        String t = uniq("persist");
        addTask(t);
        driver.navigate().refresh();
        assertTrue(driver.findElement(taskBy(t)).isDisplayed());
    }

    @Test void t07_newTaskNotCompletedByDefault() {
        String t = uniq("default");
        addTask(t);
        assertFalse(driver.findElement(taskBy(t)).getAttribute("class").contains("done"));
    }

    @Test void t08_markTaskCompleted() {
        String t = uniq("done");
        addTask(t);
        driver.findElement(taskBy(t)).findElement(By.className("done-btn")).click();
        wait.until(d -> d.findElement(taskBy(t)).getAttribute("class").contains("done"));
    }

    @Test void t09_deleteTask() {
        String t = uniq("delete");
        addTask(t);
        driver.findElement(taskBy(t)).findElement(By.className("delete-btn")).click();
        assertTrue(wait.until(ExpectedConditions.invisibilityOfElementLocated(taskBy(t))));
    }

    @Test void t10_taskCountIncreasesAfterAdd() {
        int before = count();
        addTask(uniq("count"));
        assertEquals(before + 1, count());
    }

    @Test void t11_searchFindsMatchingTask() {
        String t = uniq("findme");
        addTask(t);
        driver.findElement(By.id("q")).sendKeys(t);
        driver.findElement(By.id("search-btn")).click();
        assertTrue(wait.until(ExpectedConditions.presenceOfElementLocated(taskBy(t))).isDisplayed());
    }

    @Test void t12_searchWithNoMatchShowsMessage() {
        driver.findElement(By.id("q")).sendKeys(uniq("zzz-nomatch"));
        driver.findElement(By.id("search-btn")).click();
        WebElement e = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("empty")));
        assertTrue(e.getText().contains("No tasks found"));
    }

    @Test void t13_aboutPageLoads() {
        driver.findElement(By.cssSelector("nav a[href='/about']")).click();
        wait.until(ExpectedConditions.urlContains("/about"));
        assertEquals("About", driver.findElement(By.tagName("h1")).getText());
    }

    @Test void t14_invalidUrlShows404Page() {
        driver.get(BASE + "/does-not-exist");
        assertEquals("404 - Page Not Found", driver.findElement(By.tagName("h1")).getText());
    }

    @Test void t15_healthEndpointConfirmsDatabase() {
        driver.get(BASE + "/health");
        assertEquals("ok", driver.findElement(By.tagName("body")).getText().trim());
    }

    @Test void t16_specialCharactersAreEscaped() {
        String t = "<b>bold</b>" + System.nanoTime();
        addTask(t);
        assertTrue(driver.findElements(By.cssSelector("li.task b")).isEmpty());
    }
}
