package org.vaadin.example;

import com.vaadin.cdi.annotation.CdiComponent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import java.util.List;
import java.util.NoSuchElementException;

@Route("")
@CdiComponent
public class MainView extends VerticalLayout {

    @Inject
    private ProductService productService;

    private final Grid<ProductDto> grid = new Grid<>(ProductDto.class, false);
    private final TextField search = new TextField("Find by SKU");
    private final ComboBox<Category> categoryFilter = new ComboBox<>("Category");
    private final ProductEditor editor = new ProductEditor(this::save, this::closeEditor, this::confirmDelete);
    private final Span emptyState = new Span();
    private ProductDto editing;

    @PostConstruct
    public void init() {
        setId("catalog-view");
        addClassName("catalog-view");
        setSizeFull();

        configureGrid();
        emptyState.setId("catalog-empty-state");
        emptyState.addClassName("catalog-empty-state");
        VerticalLayout results = new VerticalLayout(grid, emptyState);
        results.addClassName("catalog-results");
        results.setSizeFull();
        results.setPadding(false);
        results.expand(grid);
        HorizontalLayout content = new HorizontalLayout(results, editor);
        content.addClassName("catalog-content");
        content.setSizeFull();
        content.setFlexGrow(1, results);
        add(new H1("Product catalog"), buildToolbar(), content);
        expand(content);
        refresh();
    }

    private HorizontalLayout buildToolbar() {
        search.setId("catalog-search");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.EAGER);
        search.addValueChangeListener(event -> applyFilters());
        categoryFilter.setId("catalog-category-filter");
        categoryFilter.setItems(Category.values());
        categoryFilter.setPlaceholder("All categories");
        categoryFilter.setClearButtonVisible(true);
        categoryFilter.addValueChangeListener(event -> applyFilters());
        Button add = new Button("Add product", event -> {
            grid.deselectAll();
            editing = null;
            editor.openCreate();
        });
        add.setId("catalog-add");
        add.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        HorizontalLayout filters = new HorizontalLayout(search, categoryFilter, add);
        filters.addClassName("catalog-filters");
        filters.setAlignItems(Alignment.BASELINE);
        filters.getStyle().set("flex-wrap", "wrap");
        return filters;
    }

    private void configureGrid() {

        grid.setId("catalog-grid");
        grid.addClassName("catalog-grid");
        grid.addColumn(ProductDto::getSku).setHeader("SKU").setSortable(true);
        grid.addColumn(ProductDto::getName).setHeader("Name").setSortable(true);
        grid.addColumn(ProductDto::getCategory).setHeader("Category").setSortable(true);
        grid.addColumn(product -> product.getPrice() == null ? "" :
                String.format(java.util.Locale.GERMANY, "%.2f €", product.getPrice()))
                .setHeader("Price");
        grid.addComponentColumn(product -> {
            Button editButton = new Button("Edit", event -> edit(product));
            editButton.addClassName("catalog-row-edit");
            editButton.getElement().setAttribute("aria-label", "Edit " + product.getSku());
            Button deleteButton = new Button("Delete", event -> confirmDelete(product));
            deleteButton.addClassName("catalog-row-delete");
            deleteButton.addThemeVariants(ButtonVariant.LUMO_ERROR);
            deleteButton.getElement().setAttribute("aria-label", "Delete " + product.getSku());
            HorizontalLayout actions = new HorizontalLayout(editButton, deleteButton);
            actions.addClassName("catalog-row-actions");
            return actions;
        }).setHeader("Actions");
        grid.setSizeFull();
        grid.asSingleSelect().addValueChangeListener(event -> {
            if (event.getValue() != null) {
                edit(event.getValue());
            }
        });

    }

    private void edit(ProductDto product) {
        editing = product;
        editor.openEdit(product);
    }

    private void closeEditor() {
        editing = null;
        editor.close();
        grid.deselectAll();
    }

    private void save(boolean creating, ProductDto candidate) {
        try {
            if (creating) {
                if (productService.findBySku(candidate.getSku()).isPresent()) {
                    editor.showSkuError("A product with this SKU already exists");
                    return;
                }
                productService.create(candidate);
            } else {
                productService.update(candidate);
            }
            closeEditor();
            refresh();
            Notification.show("Product saved");
        } catch (NoSuchElementException exception) {
            showError("Product no longer exists. Refresh the catalog and try again.");
        } catch (IllegalArgumentException | NullPointerException exception) {
            showError("Check the product details: " + exception.getMessage());
        } catch (RuntimeException exception) {
            showError("Could not save product. Check the database connection and try again.");
        }
    }

    private void confirmDelete(ProductDto product) {
        String productSku = product.getSku();
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setId("catalog-delete-confirmation");
        dialog.setHeader("Delete product?");
        dialog.setText("Delete product " + productSku + "?");
        dialog.setCancelable(true);
        dialog.setConfirmText("Delete");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(event -> {
            try {
                if (productService.findBySku(productSku).isEmpty()) {
                    showError("Product no longer exists. Refresh the catalog and try again.");
                    refresh();
                    return;
                }
                productService.delete(productSku);
                if (editing != null && productSku.equals(editing.getSku())) {
                    closeEditor();
                }
                refresh();
                Notification.show("Product deleted");
            } catch (RuntimeException exception) {
                showError("Could not delete product. Check the database connection and try again.");
            }
        });
        dialog.open();
    }

    private void refresh() {
        applyFilters();
    }

    private void applyFilters() {
        String query = search.getValue().strip();
        Category selected = categoryFilter.getValue();
        try {
            List<ProductDto> products = query.isBlank()
                    ? (selected == null ? productService.listProducts() : productService.listByCategory(selected))
                    : productService.findBySku(query)
                            .filter(product -> selected == null || product.getCategory() == selected)
                            .stream().toList();
            grid.setItems(products);
            emptyState.setText(query.isBlank() ? "No products found. Add a product or change the category."
                    : "No product found for this SKU and category. Check the SKU or change the category.");
            emptyState.setVisible(products.isEmpty());
        } catch (RuntimeException exception) {
            grid.setItems(List.of());
            emptyState.setText("Products could not be loaded. Check the database connection and try again.");
            emptyState.setVisible(true);
            showError("Could not load products. Check the database connection and try again.");
        }
    }

    private void showError(String message) {
        Notification notification = Notification.show(message);
        notification.setId("catalog-error");
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
