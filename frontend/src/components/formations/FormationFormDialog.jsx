import {
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Stack,
  TextField,
} from '@mui/material';

function FormationFormDialog({
  open,
  title,
  fields,
  values,
  submitting,
  onChange,
  onClose,
  onSubmit,
}) {
  const handleSubmit = (event) => {
    event.preventDefault();
    onSubmit();
  };

  return (
    <Dialog open={open} onClose={submitting ? undefined : onClose} maxWidth="sm" fullWidth>
      <Box component="form" onSubmit={handleSubmit}>
        <DialogTitle sx={{ fontWeight: 700, color: '#1E293B' }}>{title}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {fields.map((field) => {
              const isSelect = field.type === 'select';
              const isNumber = field.type === 'number';

              return (
                <TextField
                  key={field.name}
                  select={isSelect}
                  label={field.label}
                  type={!isSelect ? field.type || 'text' : undefined}
                  value={values[field.name] ?? ''}
                  onChange={(e) => onChange(field.name, e.target.value)}
                  required={Boolean(field.required)}
                  multiline={Boolean(field.multiline)}
                  rows={field.rows}
                  placeholder={field.placeholder}
                  helperText={field.helperText}
                  fullWidth
                  slotProps={
                    isNumber
                      ? {
                          htmlInput: {
                            min: field.min,
                            step: field.step ?? 'any',
                          },
                        }
                      : undefined
                  }
                >
                  {isSelect &&
                    (field.options || []).map((option) => (
                      <MenuItem key={option.value} value={option.value}>
                        {option.label}
                      </MenuItem>
                    ))}
                </TextField>
              );
            })}
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={onClose} disabled={submitting} color="inherit">
            Annuler
          </Button>
          <Button type="submit" variant="contained" disabled={submitting}>
            {submitting ? 'Enregistrement...' : 'Enregistrer'}
          </Button>
        </DialogActions>
      </Box>
    </Dialog>
  );
}

export default FormationFormDialog;
