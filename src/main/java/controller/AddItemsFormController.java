package controller;

import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXComboBox;
import com.jfoenix.controls.JFXTextField;
import dto.ItemDto;
import dto.SupplierDto;
import dto.tm.ItemTM;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import repository.DaoFactory;
import repository.custom.ItemDao;
import repository.custom.SupplierDao;
import utill.AppNavigator;
import utill.ItemImageStorageUtil;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

public class AddItemsFormController implements Initializable {
    private static final int MAX_IMAGES = 5;
    private static final String ITEM_CODE_PREFIX = "ITM-";
    private static final String ITEM_CARD_META_STYLE = "item-card-meta";

    @FXML
    private AnchorPane lodeFormContent;
    @FXML
    private JFXTextField txtItemCode;
    @FXML
    private JFXComboBox<Integer> cmbSupplierId;
    @FXML
    private JFXTextField txtSupplierName;
    @FXML
    private JFXTextField txtDescription;
    @FXML
    private JFXTextField txtQuantity;
    @FXML
    private JFXTextField txtSellingPrice;
    @FXML
    private JFXTextField txtBuyingPrice;
    @FXML
    private JFXTextField txtType;
    @FXML
    private JFXTextField txtSize;
    @FXML
    private JFXTextField txtSearch;
    @FXML
    private TilePane itemCardGrid;
    @FXML
    private Label lblItemCount;
    @FXML
    private Label lblImageHint;
    @FXML
    private ImageView imgPreview1;
    @FXML
    private ImageView imgPreview2;
    @FXML
    private ImageView imgPreview3;
    @FXML
    private ImageView imgPreview4;
    @FXML
    private ImageView imgPreview5;
    @FXML
    private ImageView imgDetailPrimary;
    @FXML
    private Label lblDetailTitle;
    @FXML
    private Label lblDetailCode;
    @FXML
    private Label lblDetailSupplier;
    @FXML
    private Label lblDetailPrice;
    @FXML
    private Label lblDetailQuantity;
    @FXML
    private Label lblDetailTypeSize;
    @FXML
    private Label lblDetailImageCount;
    @FXML
    private Label lblCarouselCounter;
    @FXML
    private HBox thumbnailContainer;
    @FXML
    private JFXButton btnUpdate;
    @FXML
    private JFXButton btnDelete;

    private final ItemDao itemDao = DaoFactory.getDaoFactory().getDaoType(DaoFactory.DaoType.ITEM);
    private final SupplierDao supplierDao = DaoFactory.getDaoFactory().getDaoType(DaoFactory.DaoType.SUPPLIER);
    private final Map<Integer, String> supplierNames = new HashMap<>();
    private final List<ImageView> previewImageViews = new ArrayList<>();
    private final List<File> selectedImageFiles = new ArrayList<>();
    private final List<String> currentImageUris = new ArrayList<>();
    private final List<String> carouselImageUris = new ArrayList<>();
    private final List<ItemTM> cachedItems = new ArrayList<>();

    private Integer selectedItemId;
    private int currentCarouselIndex;
    private String placeholderImageUri;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        placeholderImageUri = resolvePlaceholderImageUri();
        previewImageViews.add(imgPreview1);
        previewImageViews.add(imgPreview2);
        previewImageViews.add(imgPreview3);
        previewImageViews.add(imgPreview4);
        previewImageViews.add(imgPreview5);

        itemCardGrid.setPrefColumns(4);
        itemCardGrid.setPrefTileWidth(236);
        itemCardGrid.setPrefTileHeight(310);
        itemCardGrid.setHgap(16);
        itemCardGrid.setVgap(16);
        itemCardGrid.setPadding(new Insets(8));
        itemCardGrid.setAlignment(Pos.TOP_LEFT);
        itemCardGrid.setTileAlignment(Pos.TOP_LEFT);

        cmbSupplierId.valueProperty().addListener((observable, oldValue, newValue) -> updateSupplierNameField(newValue));
        txtSearch.textProperty().addListener((observable, oldValue, newValue) -> renderItemCards());

        loadSuppliers();
        clearFormInternal();
        loadItems();
        resetDetailPane();
    }

    @FXML
    public void backBtnOnAction() throws IOException {
        AppNavigator.setContent(lodeFormContent, "/view/dash_bord_form.fxml");
    }

    @FXML
    public void chooseImagesOnAction() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select up to 5 item images");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Image files", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp", "*.webp")
        );

        List<File> files = fileChooser.showOpenMultipleDialog(lodeFormContent.getScene() == null ? null : lodeFormContent.getScene().getWindow());
        if (files == null || files.isEmpty()) {
            return;
        }
        if (files.size() > MAX_IMAGES) {
            showError("You can select up to 5 images for one item.");
            return;
        }

        selectedImageFiles.clear();
        selectedImageFiles.addAll(files);
        updateImagePreviewsFromFiles(selectedImageFiles);
        lblImageHint.setText(selectedImageFiles.size() + " image(s) selected. They will be stored with this item.");
    }

    @FXML
    public void btnClearOnAction() {
        clearFormInternal();
        resetDetailPane();
    }

    @FXML
    public void btnSaveOnAction() {
        if (!validateForm()) {
            return;
        }

        try {
            List<String> storedImageUris = ItemImageStorageUtil.replaceImages(txtItemCode.getText().trim(), selectedImageFiles, Collections.emptyList());
            boolean isSaved = itemDao.save(buildItemDto(storedImageUris));
            if (isSaved) {
                new Alert(Alert.AlertType.INFORMATION, "Item saved successfully.").show();
                loadItems();
                clearFormInternal();
            } else {
                showError("Unable to save the item.");
            }
        } catch (SQLException | ClassNotFoundException | IOException exception) {
            showError(exception.getMessage());
        }
    }

    @FXML
    public void btnUpdateOnAction() {
        if (selectedItemId == null) {
            showError("Select an item card before updating.");
            return;
        }
        if (!validateForm()) {
            return;
        }

        try {
            List<String> storedImageUris = ItemImageStorageUtil.replaceImages(txtItemCode.getText().trim(), selectedImageFiles, currentImageUris);
            boolean isUpdated = itemDao.update(buildItemDto(storedImageUris), selectedItemId);
            if (isUpdated) {
                new Alert(Alert.AlertType.INFORMATION, "Item updated successfully.").show();
                loadItems();
                selectItemById(selectedItemId);
            } else {
                showError("Unable to update the selected item.");
            }
        } catch (SQLException | ClassNotFoundException | IOException exception) {
            showError(exception.getMessage());
        }
    }

    @FXML
    public void btnDeleteOnAction() {
        if (selectedItemId == null) {
            showError("Select an item card before deleting.");
            return;
        }

        try {
            boolean isDeleted = itemDao.delete(selectedItemId);
            if (isDeleted) {
                ItemImageStorageUtil.deleteItemImages(txtItemCode.getText().trim());
                new Alert(Alert.AlertType.INFORMATION, "Item deleted successfully.").show();
                loadItems();
                clearFormInternal();
                resetDetailPane();
            } else {
                showError("Unable to delete the selected item.");
            }
        } catch (SQLException | ClassNotFoundException | IOException exception) {
            showError(exception.getMessage());
        }
    }

    @FXML
    public void prevCarouselOnAction() {
        if (carouselImageUris.isEmpty()) {
            return;
        }
        currentCarouselIndex = (currentCarouselIndex - 1 + carouselImageUris.size()) % carouselImageUris.size();
        updateCarouselImage();
    }

    @FXML
    public void nextCarouselOnAction() {
        if (carouselImageUris.isEmpty()) {
            return;
        }
        currentCarouselIndex = (currentCarouselIndex + 1) % carouselImageUris.size();
        updateCarouselImage();
    }

    private void loadSuppliers() {
        supplierNames.clear();
        cmbSupplierId.getItems().clear();

        try {
            List<SupplierDto> suppliers = supplierDao.findAllSuppliers();
            for (SupplierDto supplier : suppliers) {
                supplierNames.put(supplier.getSupplierId(), supplier.getSupplierName());
                cmbSupplierId.getItems().add(supplier.getSupplierId());
            }
        } catch (SQLException | ClassNotFoundException exception) {
            showError("Failed to load suppliers: " + exception.getMessage());
        }
    }

    private void loadItems() {
        try {
            cachedItems.clear();
            cachedItems.addAll(itemDao.findAll());
            lblItemCount.setText(cachedItems.size() + " item(s)");
            renderItemCards();
            if (selectedItemId != null) {
                selectItemById(selectedItemId);
            }
        } catch (SQLException | ClassNotFoundException exception) {
            showError(exception.getMessage());
        }
    }

    private void renderItemCards() {
        itemCardGrid.getChildren().clear();
        String keyword = txtSearch.getText() == null ? "" : txtSearch.getText().trim().toLowerCase(Locale.ROOT);

        for (ItemTM item : cachedItems) {
            if (!matchesFilter(item, keyword)) {
                continue;
            }
            itemCardGrid.getChildren().add(createItemCard(item));
        }

        if (itemCardGrid.getChildren().isEmpty()) {
            Label emptyLabel = new Label("No items match the current search.");
            emptyLabel.getStyleClass().add("section-subtitle");
            itemCardGrid.getChildren().add(emptyLabel);
        }
    }

    private boolean matchesFilter(ItemTM item, String keyword) {
        if (keyword.isEmpty()) {
            return true;
        }
        return safeContains(item.getItemCode(), keyword)
                || safeContains(item.getDescription(), keyword)
                || safeContains(item.getType(), keyword)
                || safeContains(item.getSize(), keyword)
                || safeContains(item.getSupplierId(), keyword);
    }

    private boolean safeContains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private Node createItemCard(ItemTM item) {
        VBox card = new VBox(10);
        card.getStyleClass().add("item-card");
        card.setAlignment(Pos.TOP_LEFT);
        card.setPadding(new Insets(14));
        card.setPrefWidth(220);
        card.setMinWidth(220);
        card.setMaxWidth(220);
        card.setPrefHeight(286);
        card.setMinHeight(286);

        StackPane mediaFrame = new StackPane();
        mediaFrame.getStyleClass().add("item-card-media");
        mediaFrame.setAlignment(Pos.CENTER);
        mediaFrame.setPrefSize(192, 140);
        mediaFrame.setMinSize(192, 140);
        mediaFrame.setMaxSize(192, 140);

        ImageView imageView = new ImageView(loadImage(item.getImagePaths().isEmpty() ? placeholderImageUri : item.getImagePaths().get(0)));
        imageView.setFitWidth(192);
        imageView.setFitHeight(140);
        imageView.setPreserveRatio(false);
        imageView.setSmooth(true);
        imageView.getStyleClass().add("item-card-image");
        mediaFrame.getChildren().add(imageView);

        Label title = new Label(item.getDescription() == null || item.getDescription().isBlank() ? item.getItemCode() : item.getDescription());
        title.getStyleClass().add("item-card-title");
        title.setWrapText(true);
        title.setMaxWidth(192);

        Label code = new Label(item.getItemCode());
        code.getStyleClass().add(ITEM_CARD_META_STYLE);

        Label pricing = new Label(String.format(Locale.ROOT, "Sell: %.2f | Buy: %.2f", item.getSellingPrice(), item.getBuyingPrice()));
        pricing.getStyleClass().add(ITEM_CARD_META_STYLE);
        pricing.setWrapText(true);

        Label stock = new Label("Qty: " + item.getQuantity() + " • " + defaultText(item.getType(), "Type n/a") + " • " + defaultText(item.getSize(), "Size n/a"));
        stock.getStyleClass().add(ITEM_CARD_META_STYLE);
        stock.setWrapText(true);

        Label imageCount = new Label(item.getImagePaths().size() + " image(s)");
        imageCount.getStyleClass().add(ITEM_CARD_META_STYLE);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        card.getChildren().addAll(mediaFrame, title, code, pricing, stock, spacer, imageCount);
        card.setOnMouseClicked(event -> selectItem(item));
        return card;
    }

    private void selectItem(ItemTM item) {
        selectedItemId = item.getId();
        txtItemCode.setText(item.getItemCode());
        txtDescription.setText(defaultText(item.getDescription(), ""));
        txtQuantity.setText(String.valueOf(item.getQuantity()));
        txtSellingPrice.setText(formatDecimal(item.getSellingPrice()));
        txtBuyingPrice.setText(formatDecimal(item.getBuyingPrice()));
        txtType.setText(defaultText(item.getType(), ""));
        txtSize.setText(defaultText(item.getSize(), ""));

        Integer supplierId = parseInteger(item.getSupplierId());
        cmbSupplierId.getSelectionModel().select(supplierId);
        updateSupplierNameField(supplierId);

        currentImageUris.clear();
        currentImageUris.addAll(item.getImagePaths());
        selectedImageFiles.clear();
        updateImagePreviewsFromUris(currentImageUris);
        lblImageHint.setText(currentImageUris.isEmpty()
                ? "This item has no stored images yet."
                : currentImageUris.size() + " stored image(s) available for this item.");

        showSelectedItemDetails(item);
        btnUpdate.setDisable(false);
        btnDelete.setDisable(false);
    }

    private void selectItemById(Integer itemId) {
        for (ItemTM item : cachedItems) {
            if (item.getId().equals(itemId)) {
                selectItem(item);
                return;
            }
        }
        resetDetailPane();
    }

    private void showSelectedItemDetails(ItemTM item) {
        lblDetailTitle.setText(defaultText(item.getDescription(), item.getItemCode()));
        lblDetailCode.setText("Code: " + defaultText(item.getItemCode(), "-") + " | Supplier: " + defaultText(item.getSupplierId(), "-"));
        lblDetailSupplier.setText("Supplier name: " + supplierNames.getOrDefault(parseInteger(item.getSupplierId()), "Not linked"));
        lblDetailPrice.setText(String.format(Locale.ROOT, "Selling %.2f | Buying %.2f", item.getSellingPrice(), item.getBuyingPrice()));
        lblDetailQuantity.setText("Quantity on hand: " + item.getQuantity());
        lblDetailTypeSize.setText("Type: " + defaultText(item.getType(), "-") + " | Size: " + defaultText(item.getSize(), "-"));
        lblDetailImageCount.setText(item.getImagePaths().size() + " stored image(s)");

        carouselImageUris.clear();
        carouselImageUris.addAll(item.getImagePaths());
        currentCarouselIndex = 0;
        refreshThumbnailStrip();
        updateCarouselImage();
    }

    private void resetDetailPane() {
        lblDetailTitle.setText("Select an item card");
        lblDetailCode.setText("Code and supplier details will appear here.");
        lblDetailSupplier.setText("Supplier name: -");
        lblDetailPrice.setText("Selling - | Buying -");
        lblDetailQuantity.setText("Quantity on hand: -");
        lblDetailTypeSize.setText("Type: - | Size: -");
        lblDetailImageCount.setText("0 stored image(s)");
        carouselImageUris.clear();
        thumbnailContainer.getChildren().clear();
        imgDetailPrimary.setImage(loadImage(placeholderImageUri));
        lblCarouselCounter.setText("0 / 0");
    }

    private void refreshThumbnailStrip() {
        thumbnailContainer.getChildren().clear();
        if (carouselImageUris.isEmpty()) {
            return;
        }

        for (int i = 0; i < carouselImageUris.size(); i++) {
            final int imageIndex = i;
            ImageView thumbnail = new ImageView(loadImage(carouselImageUris.get(i)));
            thumbnail.setFitWidth(68);
            thumbnail.setFitHeight(68);
            thumbnail.setPreserveRatio(true);
            thumbnail.getStyleClass().add("thumbnail-image");
            thumbnail.setOnMouseClicked(event -> {
                currentCarouselIndex = imageIndex;
                updateCarouselImage();
            });
            thumbnailContainer.getChildren().add(thumbnail);
        }
    }

    private void updateCarouselImage() {
        if (carouselImageUris.isEmpty()) {
            imgDetailPrimary.setImage(loadImage(placeholderImageUri));
            lblCarouselCounter.setText("0 / 0");
            return;
        }

        imgDetailPrimary.setImage(loadImage(carouselImageUris.get(currentCarouselIndex)));
        lblCarouselCounter.setText((currentCarouselIndex + 1) + " / " + carouselImageUris.size());
    }

    private void clearFormInternal() {
        selectedItemId = null;
        txtDescription.clear();
        txtQuantity.clear();
        txtSellingPrice.clear();
        txtBuyingPrice.clear();
        txtType.clear();
        txtSize.clear();
        txtSearch.clear();
        txtSupplierName.clear();
        cmbSupplierId.getSelectionModel().clearSelection();
        currentImageUris.clear();
        selectedImageFiles.clear();
        updateImagePreviewsFromUris(Collections.emptyList());
        lblImageHint.setText("You can store up to 5 images for each item.");
        btnUpdate.setDisable(true);
        btnDelete.setDisable(true);
        generateNextItemCode();
    }

    private void generateNextItemCode() {
        try {
            int nextId = itemDao.findLastId() + 1;
            txtItemCode.setText(String.format(Locale.ROOT, ITEM_CODE_PREFIX + "%04d", nextId));
        } catch (SQLException | ClassNotFoundException exception) {
            txtItemCode.setText(ITEM_CODE_PREFIX + "0001");
        }
    }

    private boolean validateForm() {
        if (txtItemCode.getText() == null || txtItemCode.getText().trim().isEmpty()) {
            showError("Item code is required.");
            return false;
        }
        if (cmbSupplierId.getSelectionModel().getSelectedItem() == null) {
            showError("Select a supplier for the item.");
            return false;
        }
        if (txtDescription.getText() == null || txtDescription.getText().trim().isEmpty()) {
            showError("Enter an item description.");
            return false;
        }
        try {
            int quantity = Integer.parseInt(txtQuantity.getText().trim());
            if (quantity < 0) {
                showError("Quantity cannot be negative.");
                return false;
            }
        } catch (Exception exception) {
            showError("Enter a valid quantity.");
            return false;
        }
        if (!isValidDecimal(txtSellingPrice.getText())) {
            showError("Enter a valid selling price.");
            return false;
        }
        if (!isValidDecimal(txtBuyingPrice.getText())) {
            showError("Enter a valid buying price.");
            return false;
        }
        if (selectedImageFiles.size() > MAX_IMAGES) {
            showError("Only 5 images are allowed per item.");
            return false;
        }
        return true;
    }

    private boolean isValidDecimal(String value) {
        try {
            return Double.parseDouble(value.trim()) >= 0;
        } catch (Exception exception) {
            return false;
        }
    }

    private ItemDto buildItemDto(List<String> imageUris) {
        List<String> sanitized = ItemImageStorageUtil.sanitizeUris(imageUris);
        return new ItemDto(
                txtItemCode.getText().trim(),
                txtDescription.getText().trim(),
                Integer.parseInt(txtQuantity.getText().trim()),
                Double.parseDouble(txtSellingPrice.getText().trim()),
                Double.parseDouble(txtBuyingPrice.getText().trim()),
                txtType.getText() == null ? "" : txtType.getText().trim(),
                txtSize.getText() == null ? "" : txtSize.getText().trim(),
                String.valueOf(cmbSupplierId.getSelectionModel().getSelectedItem()),
                getImageAt(sanitized, 0),
                getImageAt(sanitized, 1),
                getImageAt(sanitized, 2),
                getImageAt(sanitized, 3),
                getImageAt(sanitized, 4)
        );
    }

    private String getImageAt(List<String> imageUris, int index) {
        return index < imageUris.size() ? imageUris.get(index) : null;
    }

    private void updateSupplierNameField(Integer supplierId) {
        txtSupplierName.setText(supplierId == null ? "" : supplierNames.getOrDefault(supplierId, ""));
    }

    private void updateImagePreviewsFromFiles(List<File> files) {
        List<String> previewUris = new ArrayList<>();
        for (File file : files) {
            previewUris.add(file.toURI().toString());
        }
        updateImagePreviewsFromUris(previewUris);
    }

    private void updateImagePreviewsFromUris(List<String> imageUris) {
        for (int i = 0; i < previewImageViews.size(); i++) {
            String imageUri = i < imageUris.size() ? imageUris.get(i) : placeholderImageUri;
            previewImageViews.get(i).setImage(loadImage(imageUri));
        }
    }

    private Image loadImage(String imageUri) {
        try {
            if (imageUri != null && !imageUri.isBlank()) {
                return new Image(imageUri, true);
            }
        } catch (Exception ignored) {
            // Invalid or missing image URIs fall back to the packaged placeholder image.
        }
        return new Image(placeholderImageUri, true);
    }

    private String resolvePlaceholderImageUri() {
        URL placeholder = getClass().getResource("/img/icons8-more-details-64.png");
        return placeholder != null ? placeholder.toExternalForm() : "";
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private Integer parseInteger(String value) {
        try {
            return value == null || value.isBlank() ? null : Integer.valueOf(value.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private String formatDecimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).show();
    }
}
