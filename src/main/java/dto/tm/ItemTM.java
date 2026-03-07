package dto.tm;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class ItemTM {
    private Integer id;
    private String itemCode;
    private String description;
    private int quantity;
    private double sellingPrice;
    private double buyingPrice;
    private String type;
    private String size;
    private String supplierId;
    private String imagePath1;
    private String imagePath2;
    private String imagePath3;
    private String imagePath4;
    private String imagePath5;

    public List<String> getImagePaths() {
        List<String> imagePaths = new ArrayList<>();
        addImagePath(imagePaths, imagePath1);
        addImagePath(imagePaths, imagePath2);
        addImagePath(imagePaths, imagePath3);
        addImagePath(imagePaths, imagePath4);
        addImagePath(imagePaths, imagePath5);
        return imagePaths;
    }

    private void addImagePath(List<String> imagePaths, String imagePath) {
        if (imagePath != null && !imagePath.trim().isEmpty()) {
            imagePaths.add(imagePath.trim());
        }
    }
}
