package com.lab.reservation.dto;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class UserImportResultDTO {
    private boolean success;
    private String message;
    private int successCount;
    private int errorCount;
    private List<ImportError> errors = new ArrayList<>();

    @Data
    public static class ImportError {
        private int rowNumber;
        private String message;

        public ImportError(int rowNumber, String message) {
            this.rowNumber = rowNumber;
            this.message = message;
        }
    }
}
