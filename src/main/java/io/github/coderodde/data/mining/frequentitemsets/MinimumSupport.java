package io.github.coderodde.data.mining.frequentitemsets;

/**
 * Represents a minimum support threshold in the range <code>(0, 1]</code>.
 */
public final record MinimumSupport(double value) {
    
    public MinimumSupport {
        if (Double.isNaN(value)) {
            throw new IllegalArgumentException("The minimum support is NaN.");
        }
        
        if (!(0.0 < value && value <= 1.0)) {
            throw new IllegalArgumentException(
                "Minimum support must be in (0, 1], value given: " + value);
        }
    }
    
    @Override
    public boolean equals(Object o) {
        if (o == this) {
            return true;
        }
        
        if (!(o instanceof MinimumSupport other)) {
            return false;
        }
        
        return value == other.value();
    }
}
