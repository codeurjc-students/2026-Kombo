package es.urjc.kombo.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

// A real Chrome browser: an employee opens the inventory from the navigation bar and sees the stock of each
// ingredient, the ones that need stock first (low stock in orange), without anything to change, and the switch that
// shows only those
class EmployeeInventoryE2E extends E2ETestSupport {

    @Test
    void anEmployeeSeesTheInventoryReadOnly() {
        logIn("employee@kombo.com", "employee");
        waitForSession();

        clickInNavbar(By.linkText("Inventario"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.id("inventory-title"), "Inventario"));

        // Bacon is below its alert limit in the sample data: it comes before the ingredients with enough stock
        WebElement bacon = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//tr[td/span[normalize-space()='Bacon']]")));
        assertThat(bacon.getAttribute("class")).contains("stock-low");
        assertThat(bacon.getText()).contains("lonchas", "Stock bajo");
        assertThat(driver.findElement(By.cssSelector("tbody tr:first-child")).getAttribute("class"))
                .containsAnyOf("stock-low", "stock-out");
        assertThat(driver.findElement(By.xpath("//tr[td/span[normalize-space()='Pan de hamburguesa']]")).getText())
                .contains("Correcto");
        assertThat(driver.findElements(By.cssSelector("main input[type='number']"))).isEmpty();
        assertThat(driver.findElements(By.xpath("//main//button[normalize-space()='Guardar']"))).isEmpty();

        // The switch leaves only the ingredients that ran out or are low
        click(By.id("low-stock-only"));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(
                By.xpath("//tr[td/span[normalize-space()='Pan de hamburguesa']]")));
        assertThat(driver.findElements(By.cssSelector("tbody tr")))
                .allSatisfy(row -> assertThat(row.getAttribute("class")).containsAnyOf("stock-low", "stock-out"));
        assertThat(driver.findElement(By.cssSelector("tbody")).getText()).contains("Bacon");
    }
}
