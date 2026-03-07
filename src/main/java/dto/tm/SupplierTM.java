package dto.tm;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class SupplierTM {
    private Integer supplierId;
    private String title;
    private String supplierName;
    private String company;
    private String contact;
    private String email;
}

