package es.urjc.kombo.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

// A real Chrome browser: an employee opens the inventory from the navigation bar and sees the stock of each
// ingredient, the ones with low stock in orange, without anything to change
class EmployeeInventoryE2E extends E2ETestSupport {

    @Test
    void anEmployeeSeesTheInventoryReadOnly() {
        logIn("employee@kombo.com", "employee");
        waitForSession();

        clickInNavbar(By.linkText("Inventario"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.id("inventory-title"), "Inventario"));

        // Bacon is below its alert limit in the sample data
        WebElement bacon = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//tr[td/span[normalize-space()='Bacon']]")));
        assertThat(bacon.getAttribute("class")).contains("stock-low");
        assertThat(bacon.getText()).contains("lonchas", "Stock bajo");
        assertThat(driver.findElement(By.xpath("//tr[td/span[normalize-space()='Pan de hamburguesa']]")).getText())
                .contains("Correcto");
        assertThat(driver.findElements(By.cssSelector("main input"))).isEmpty();
        assertThat(driver.findElements(By.xpath("//main//button[normalize-space()='Guardar']"))).isEmpty();
    }
}
