import {
  Box,
  CircularProgress,
  IconButton,
  Paper,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Tooltip,
  Typography,
} from '@mui/material';
import DeleteOutlineIcon from '@mui/icons-material/DeleteOutline';
import EditOutlinedIcon from '@mui/icons-material/EditOutlined';

function FormationTable({ columns, rows, loading, emptyMessage, onEdit, onDelete }) {
  return (
    <TableContainer component={Paper} elevation={1} sx={{ borderRadius: 2 }}>
      <Table size="medium">
        <TableHead>
          <TableRow sx={{ bgcolor: '#1E293B' }}>
            {columns.map((col) => (
              <TableCell key={col.key} sx={{ color: '#FFFFFF', fontWeight: 600 }}>
                {col.label}
              </TableCell>
            ))}
            <TableCell align="right" sx={{ color: '#FFFFFF', fontWeight: 600 }}>
              Actions
            </TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {loading ? (
            <TableRow>
              <TableCell colSpan={columns.length + 1} align="center" sx={{ py: 4 }}>
                <CircularProgress size={28} />
              </TableCell>
            </TableRow>
          ) : rows.length === 0 ? (
            <TableRow>
              <TableCell colSpan={columns.length + 1} align="center" sx={{ py: 4 }}>
                <Typography variant="body2" color="text.secondary">
                  {emptyMessage}
                </Typography>
              </TableCell>
            </TableRow>
          ) : (
            rows.map((row) => (
              <TableRow key={row.id} hover>
                {columns.map((col) => (
                  <TableCell key={col.key}>
                    {col.render ? col.render(row) : row[col.key] || '—'}
                  </TableCell>
                ))}
                <TableCell align="right">
                  <Box sx={{ display: 'inline-flex', gap: 0.5 }}>
                    <Tooltip title="Modifier">
                      <IconButton
                        size="small"
                        color="primary"
                        aria-label="Modifier"
                        onClick={() => onEdit(row)}
                      >
                        <EditOutlinedIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Supprimer">
                      <IconButton
                        size="small"
                        color="error"
                        aria-label="Supprimer"
                        onClick={() => onDelete(row)}
                      >
                        <DeleteOutlineIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                  </Box>
                </TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>
    </TableContainer>
  );
}

export default FormationTable;
