package es.urjc.kombo.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

// A real Chrome browser customizes products of the sample data: a burger without lettuce and with bacon, the syrup of
// the ice cream and the burger of a kombo; the cart shows the changes and the prices of the server. The administrator
// sees the extras of the burgers in the settings page. Nothing is saved in the database.
class CustomizationE2E extends E2ETestSupport {

    private static final By DIALOG = By.cssSelector("div[role='dialog']");
    private static final By DIALOG_ADD =
            By.xpath("//div[@role='dialog']//button[starts-with(normalize-space(), 'Añadir al carrito')]");
    private static final By CART_LINES = By.cssSelector("[aria-label='Productos del carrito']");
    private static final By PRICE = By.cssSelector("[data-testid='customizer-price']");

    @Test
    void theCustomerRemovesAnIngredientAndAddsExtrasAndTheCartShowsThem() {
        driver.get(BASE_URL);
        click(By.cssSelector("button[aria-label='Añadir Hamburguesa clásica al carrito']"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(DIALOG));

        // 8,50 € without lettuce and with a bacon of 1,00 €
        click(By.xpath("//div[@role='dialog']//label[normalize-space()='Lechuga']"));
        click(By.cssSelector("div[role='dialog'] button[aria-label='Añadir Bacon']"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(PRICE, "9,50"));
        click(DIALOG_ADD);
        wait.until(ExpectedConditions.invisibilityOfElementLocated(DIALOG));

        // The syrup of the ice cream: one more of strawberry (0,50 €)
        click(By.cssSelector("button[aria-label='Añadir Sundae de chocolate al carrito']"));
        click(By.cssSelector("div[role='dialog'] button[aria-label='Añadir Sirope de fresa']"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(PRICE, "4,00"));
        click(DIALOG_ADD);
        wait.until(ExpectedConditions.invisibilityOfElementLocated(DIALOG));

        driver.get(BASE_URL + "/cart");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(CART_LINES, "sin lechuga, extra de bacon"));
        assertThat(driver.findElement(CART_LINES).getText())
                .contains("9,50", "Sirope: Sirope de chocolate, Sirope de fresa", "4,00");
    }

    @Test
    void theBurgerOfAKomboIsCustomized() {
        driver.get(BASE_URL);
        click(By.xpath("//button[normalize-space()='Kombos']"));
        click(By.cssSelector("button[aria-label='Añadir Kombo clásico al carrito']"));
        click(By.xpath("//div[@role='dialog']//button[normalize-space()='Personalizar Hamburguesa clásica']"));
        click(By.xpath("//div[@role='dialog']//label[normalize-space()='Tomate']"));
        click(DIALOG_ADD);
        wait.until(ExpectedConditions.invisibilityOfElementLocated(DIALOG));

        driver.get(BASE_URL + "/cart");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(CART_LINES,
                "Hamburguesa: Hamburguesa clásica (sin tomate)"));
    }

    @Test
    void theAdministratorSeesTheExtrasOfTheBurgers() {
        logIn("admin@kombo.com", "admin");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.cssSelector(".navbar"), "Cerrar sesión"));
        driver.get(BASE_URL + "/admin/settings");

        By burgers = By.cssSelector("form[aria-label='Extras de hamburguesas']");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(
                "form[aria-label='Extras de hamburguesas'] input[aria-label='Precio del extra 1']")));
        assertThat(driver.findElements(By.cssSelector(
                "form[aria-label='Extras de hamburguesas'] input[role='combobox']")))
                .extracting(input -> input.getAttribute("value"))
                .containsExactly("Bacon", "Carne de ternera", "Queso cheddar");
        // A repeated extra is not saved
        click(By.xpath("//form[@aria-label='Extras de hamburguesas']//button[normalize-space()='Añadir extra']"));
        click(By.xpath("//form[@aria-label='Extras de hamburguesas']"
                + "//button[starts-with(normalize-space(), 'Guardar')]"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(burgers,
                "Elige el ingrediente de cada extra o quita la línea."));
    }
}
