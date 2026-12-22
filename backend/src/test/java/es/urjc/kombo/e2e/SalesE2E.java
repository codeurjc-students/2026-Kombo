package es.urjc.kombo.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

// A real Chrome browser: the administrator opens the sales from the "Datos" link of the Administración menu
// (the sample data has orders of the last two months)
class SalesE2E extends E2ETestSupport {

    @Test
    void theAdministratorSeesTheFourChartsOfThePeriodsTheyChoose() {
        logIn("admin@kombo.com", "admin");
        waitForSession();
        clickInNavbar(By.id("admin-menu"));
        clickInNavbar(By.linkText("Datos"));
        wait.until(ExpectedConditions.urlToBe(BASE_URL + "/admin/sales"));

        wait.until(ExpectedConditions.numberOfElementsToBe(By.cssSelector(".sales-chart svg.recharts-surface[role]"),
                4));
        // At least a bar in every chart
        wait.until(ExpectedConditions.numberOfElementsToBeMoreThan(By.cssSelector(".recharts-bar-rectangle path"), 4));
        assertThat(driver.findElement(By.tagName("main")).getText())
                .contains("Ventas", "Gastos", "Ganancias", "Ventas por hora", "Productos más vendidos por hora",
                        "Ventas por día", "Productos más vendidos por día");

        // The week of a day of the calendar, from Monday to Sunday
        LocalDate lastWeek = LocalDate.now().minusDays(7);
        click(By.xpath("//button[normalize-space()='Elegir semana']"));
        setDate("sales-week", lastWeek);
        waitForDays("Lunes", "Domingo");

        // From a day to another: a single day has a single bar
        click(By.xpath("//button[normalize-space()='Elegir fechas']"));
        setDate("sales-from", lastWeek.with(DayOfWeek.MONDAY));
        setDate("sales-to", lastWeek.with(DayOfWeek.MONDAY));
        waitForDays("Lunes", "Lunes");
    }

    @Test
    void anEmployeeHasNoSales() {
        logIn("employee@kombo.com", "employee");
        waitForSession();
        assertThat(driver.findElements(By.id("admin-menu"))).isEmpty();

        driver.get(BASE_URL + "/admin/sales");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("main"), "403"));
    }

    // The first and the last day of the table of the sales by day
    private void waitForDays(String first, String last) {
        String rows = "figure[aria-label='Ventas por día'] tbody tr";
        wait.until(ExpectedConditions.attributeToBe(By.cssSelector(rows + ":first-child th"), "textContent", first));
        wait.until(ExpectedConditions.attributeToBe(By.cssSelector(rows + ":last-child th"), "textContent", last));
    }

    // What the calendar of the browser does when a day is chosen (the keys depend on the language of the browser)
    private void setDate(String id, LocalDate date) {
        WebElement field = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id(id)));
        ((JavascriptExecutor) driver).executeScript("""
                Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set.call(arguments[0], arguments[1]);
                arguments[0].dispatchEvent(new Event('input', { bubbles: true }));
                """, field, date.toString());
    }
}
