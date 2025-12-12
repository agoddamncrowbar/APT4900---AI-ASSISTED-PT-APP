import numpy as np

# Load the data
data = np.load("processed.npz", allow_pickle=True)
y_ex = data["y_ex"]

# Print unique exercises
unique_exercises = np.unique(y_ex)
print("--- MODEL EXERCISE LIST ---")
for ex_id in unique_exercises:
    print(f"Exercise ID: {ex_id}") 
    # Note: If your .npz doesn't have the string names, 
    # check your original 'segmentation.csv' to see what ID 1, 2, 3 are.