import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  MenuItem,
  Snackbar,
  Stack,
  Tab,
  Tabs,
  TextField,
  Typography,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import ConfirmDeleteDialog from '../components/formations/ConfirmDeleteDialog';
import FormationFormDialog from '../components/formations/FormationFormDialog';
import FormationTable from '../components/formations/FormationTable';
import {
  createFiliere,
  createModule,
  createSemestre,
  deleteFiliere,
  deleteModule,
  deleteSemestre,
  getFilieres,
  getEnseignants,
  getModules,
  getSemestres,
  updateFiliere,
  updateModule,
  updateSemestre,
} from '../services/formationService';

const EMPTY_FORMS = {
  filiere: { code: '', intitule: '', description: '' },
  semestre: { code: '', anneeUniversitaire: '', filiereId: '' },
  module: { code: '', intitule: '', coefficient: '', credits: '', semestreId: '', enseignantId: '' },
};

function extractApiError(error, fallbackMessage) {
  const data = error?.response?.data;
  // Le backend renvoie les erreurs de champ dans `validationErrors` (GlobalExceptionHandler).
  const fieldErrors = data?.validationErrors || data?.errors;
  if (fieldErrors && typeof fieldErrors === 'object') {
    const details = Object.values(fieldErrors).join(' • ');
    if (details) {
      return `${data.message || 'Données invalides'} : ${details}`;
    }
  }
  return data?.message || error?.message || fallbackMessage;
}

function FormationsPage() {
  const [activeTab, setActiveTab] = useState(0);

  const [filieres, setFilieres] = useState([]);
  const [allSemestres, setAllSemestres] = useState([]);
  const [semestres, setSemestres] = useState([]);
  const [modules, setModules] = useState([]);
  const [enseignants, setEnseignants] = useState([]);

  const [semestreFiliereFilter, setSemestreFiliereFilter] = useState('');
  const [moduleFiliereFilter, setModuleFiliereFilter] = useState('');
  const [moduleSemestreFilter, setModuleSemestreFilter] = useState('');

  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const [formDialog, setFormDialog] = useState({
    open: false,
    entity: 'filiere',
    editingId: null,
    values: EMPTY_FORMS.filiere,
  });

  const [deleteDialog, setDeleteDialog] = useState({
    open: false,
    entity: 'filiere',
    item: null,
  });

  const [snackbar, setSnackbar] = useState({
    open: false,
    severity: 'success',
    message: '',
  });

  const showToast = useCallback((severity, message) => {
    setSnackbar({ open: true, severity, message });
  }, []);

  const loadFormations = useCallback(async () => {
    setLoading(true);
    try {
      const [filieresData, allSemestresData, filteredSemestres, modulesData] = await Promise.all([
        getFilieres(),
        getSemestres(),
        getSemestres(semestreFiliereFilter || undefined),
        getModules({
          filiereId: moduleFiliereFilter || undefined,
          semestreId: moduleSemestreFilter || undefined,
        }),
      ]);
      setFilieres(filieresData);
      setAllSemestres(allSemestresData);
      setSemestres(filteredSemestres);
      setModules(modulesData);
    } catch (err) {
      showToast('error', extractApiError(err, 'Impossible de charger les formations'));
    } finally {
      setLoading(false);
    }
  }, [semestreFiliereFilter, moduleFiliereFilter, moduleSemestreFilter, showToast]);

  useEffect(() => {
    loadFormations();
  }, [loadFormations]);

  // La liste des enseignants ne depend pas des filtres : chargee une fois, a part,
  // pour qu'un echec n'empeche pas d'afficher les formations.
  const loadEnseignants = useCallback(async () => {
    try {
      setEnseignants(await getEnseignants());
    } catch (err) {
      showToast('error', extractApiError(err, 'Impossible de charger les enseignants'));
    }
  }, [showToast]);

  useEffect(() => {
    loadEnseignants();
  }, [loadEnseignants]);

  const availableModuleSemestres = useMemo(() => {
    if (!moduleFiliereFilter) {
      return allSemestres;
    }
    return allSemestres.filter((s) => String(s.filiereId) === String(moduleFiliereFilter));
  }, [allSemestres, moduleFiliereFilter]);

  const handleModuleFiliereFilterChange = (value) => {
    setModuleFiliereFilter(value);
    if (value && moduleSemestreFilter) {
      const stillValid = allSemestres.some(
        (s) => String(s.id) === String(moduleSemestreFilter) && String(s.filiereId) === String(value)
      );
      if (!stillValid) {
        setModuleSemestreFilter('');
      }
    }
  };

  const openCreateDialog = (entity) => {
    let initialValues = { ...EMPTY_FORMS[entity] };
    if (entity === 'semestre' && semestreFiliereFilter) {
      initialValues.filiereId = semestreFiliereFilter;
    }
    if (entity === 'module' && moduleSemestreFilter) {
      initialValues.semestreId = moduleSemestreFilter;
    }
    setFormDialog({
      open: true,
      entity,
      editingId: null,
      values: initialValues,
    });
  };

  const openEditDialog = (entity, row) => {
    let values;
    if (entity === 'filiere') {
      values = {
        code: row.code || '',
        intitule: row.intitule || '',
        description: row.description || '',
      };
    } else if (entity === 'semestre') {
      values = {
        code: row.code || '',
        anneeUniversitaire: row.anneeUniversitaire || '',
        filiereId: row.filiereId ?? '',
      };
    } else {
      values = {
        code: row.code || '',
        intitule: row.intitule || '',
        coefficient: row.coefficient ?? '',
        credits: row.credits ?? '',
        semestreId: row.semestreId ?? '',
        enseignantId: row.enseignantId ?? '',
      };
    }
    setFormDialog({
      open: true,
      entity,
      editingId: row.id,
      values,
    });
  };

  const closeFormDialog = () => {
    setFormDialog((prev) => ({ ...prev, open: false }));
  };

  const handleFieldChange = (name, value) => {
    setFormDialog((prev) => ({
      ...prev,
      values: { ...prev.values, [name]: value },
    }));
  };

  const handleSave = async () => {
    const { entity, editingId, values } = formDialog;
    setSubmitting(true);
    try {
      if (entity === 'filiere') {
        const payload = {
          code: values.code,
          intitule: values.intitule,
          description: values.description || null,
        };
        if (editingId) {
          await updateFiliere(editingId, payload);
          showToast('success', 'Filière mise à jour avec succès');
        } else {
          await createFiliere(payload);
          showToast('success', 'Filière créée avec succès');
        }
      } else if (entity === 'semestre') {
        const payload = {
          code: values.code,
          anneeUniversitaire: values.anneeUniversitaire,
          filiereId: Number(values.filiereId),
        };
        if (editingId) {
          await updateSemestre(editingId, payload);
          showToast('success', 'Semestre mis à jour avec succès');
        } else {
          await createSemestre(payload);
          showToast('success', 'Semestre créé avec succès');
        }
      } else {
        const payload = {
          code: values.code,
          intitule: values.intitule,
          coefficient: Number(values.coefficient),
          credits: Number.parseInt(values.credits, 10),
          semestreId: Number(values.semestreId),
          enseignantId: values.enseignantId ? Number(values.enseignantId) : null,
        };
        if (editingId) {
          await updateModule(editingId, payload);
          showToast('success', 'Module mis à jour avec succès');
        } else {
          await createModule(payload);
          showToast('success', 'Module créé avec succès');
        }
      }
      closeFormDialog();
      await loadFormations();
    } catch (err) {
      showToast('error', extractApiError(err, "Erreur lors de l'enregistrement"));
    } finally {
      setSubmitting(false);
    }
  };

  const openDeleteDialog = (entity, item) => {
    setDeleteDialog({ open: true, entity, item });
  };

  const handleConfirmDelete = async () => {
    const { entity, item } = deleteDialog;
    if (!item) {
      return;
    }
    setSubmitting(true);
    try {
      if (entity === 'filiere') {
        await deleteFiliere(item.id);
        showToast('success', 'Filière supprimée avec succès');
      } else if (entity === 'semestre') {
        await deleteSemestre(item.id);
        showToast('success', 'Semestre supprimé avec succès');
      } else {
        await deleteModule(item.id);
        showToast('success', 'Module supprimé avec succès');
      }
      setDeleteDialog({ open: false, entity, item: null });
      await loadFormations();
    } catch (err) {
      showToast('error', extractApiError(err, 'Suppression impossible'));
    } finally {
      setSubmitting(false);
    }
  };

  const dialogConfig = useMemo(() => {
    const isEdit = Boolean(formDialog.editingId);
    if (formDialog.entity === 'filiere') {
      return {
        title: isEdit ? 'Modifier la filière' : 'Nouvelle filière',
        fields: [
          { name: 'code', label: 'Code', required: true, placeholder: 'ex. ILSI' },
          {
            name: 'intitule',
            label: 'Intitulé',
            required: true,
            placeholder: 'ex. Ingénierie Logicielle et Systèmes Intelligents',
          },
          { name: 'description', label: 'Description', multiline: true, rows: 3 },
        ],
      };
    }
    if (formDialog.entity === 'semestre') {
      return {
        title: isEdit ? 'Modifier le semestre' : 'Nouveau semestre',
        fields: [
          {
            name: 'code',
            label: 'Code',
            required: true,
            placeholder: 'ex. S7',
            helperText: 'De S1 à S10',
          },
          {
            name: 'anneeUniversitaire',
            label: 'Année universitaire',
            required: true,
            placeholder: 'ex. 2026-2027',
            helperText: 'Format AAAA-AAAA, deux années consécutives',
          },
          {
            name: 'filiereId',
            label: 'Filière',
            type: 'select',
            required: true,
            options: filieres.map((f) => ({
              value: f.id,
              label: `${f.code} — ${f.intitule}`,
            })),
          },
        ],
      };
    }
    return {
      title: isEdit ? 'Modifier le module' : 'Nouveau module',
      fields: [
        { name: 'code', label: 'Code', required: true, placeholder: 'ex. INF-401' },
        {
          name: 'intitule',
          label: 'Intitulé',
          required: true,
          placeholder: 'ex. Architecture Microservices',
        },
        {
          name: 'coefficient',
          label: 'Coefficient',
          type: 'number',
          required: true,
          min: 0.1,
          step: 'any',
        },
        { name: 'credits', label: 'Crédits', type: 'number', required: true, min: 1, step: 1 },
        {
          name: 'semestreId',
          label: 'Semestre',
          type: 'select',
          required: true,
          options: allSemestres.map((s) => ({
            value: s.id,
            label: `${s.code} (${s.anneeUniversitaire}) — ${s.filiereCode}`,
          })),
        },
        {
          name: 'enseignantId',
          label: 'Enseignant responsable',
          type: 'select',
          helperText: 'Facultatif. Seuls les enseignants actifs sont proposés.',
          options: [
            { value: '', label: 'Aucun enseignant' },
            ...enseignants
              .filter((e) => e.actif)
              .map((e) => ({
                value: e.id,
                label: `${e.prenom} ${e.nom} — ${e.matricule}${e.specialite ? ` (${e.specialite})` : ''}`,
              })),
          ],
        },
      ],
    };
  }, [formDialog.entity, formDialog.editingId, filieres, allSemestres, enseignants]);

  const filiereColumns = [
    {
      key: 'code',
      label: 'Code',
      render: (row) => <Chip label={row.code} color="primary" size="small" variant="outlined" />,
    },
    { key: 'intitule', label: 'Intitulé' },
    { key: 'description', label: 'Description' },
  ];

  const semestreColumns = [
    {
      key: 'code',
      label: 'Code',
      render: (row) => <Chip label={row.code} color="primary" size="small" variant="outlined" />,
    },
    { key: 'anneeUniversitaire', label: 'Année universitaire' },
    {
      key: 'filiere',
      label: 'Filière',
      render: (row) => `${row.filiereCode} — ${row.filiereIntitule}`,
    },
  ];

  const moduleColumns = [
    {
      key: 'code',
      label: 'Code',
      render: (row) => <Chip label={row.code} color="primary" size="small" variant="outlined" />,
    },
    { key: 'intitule', label: 'Intitulé' },
    { key: 'coefficient', label: 'Coefficient' },
    { key: 'credits', label: 'Crédits' },
    { key: 'semestreCode', label: 'Semestre' },
    { key: 'filiereCode', label: 'Filière' },
    {
      key: 'enseignant',
      label: 'Enseignant',
      render: (row) =>
        row.enseignantNomComplet || (
          <Typography variant="body2" color="text.secondary">
            Non affecté
          </Typography>
        ),
    },
  ];

  const deleteDescription = useMemo(() => {
    const { entity, item } = deleteDialog;
    if (!item) {
      return '';
    }
    if (entity === 'filiere') {
      return `Confirmer la suppression de la filière « ${item.code} — ${item.intitule} » ?`;
    }
    if (entity === 'semestre') {
      return `Confirmer la suppression du semestre « ${item.code} (${item.anneeUniversitaire}) » ?`;
    }
    return `Confirmer la suppression du module « ${item.code} — ${item.intitule} » ?`;
  }, [deleteDialog]);

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={700} color="#1E293B" gutterBottom>
          Gestion des Formations
        </Typography>
        <Typography variant="body1" color="text.secondary">
          Administration des filières, semestres universitaires et modules pédagogiques.
        </Typography>
      </Box>

      <Card elevation={2} sx={{ borderRadius: 2 }}>
        <CardContent sx={{ p: 3 }}>
          <Tabs
            value={activeTab}
            onChange={(_e, nextTab) => setActiveTab(nextTab)}
            textColor="primary"
            indicatorColor="primary"
            sx={{ borderBottom: 1, borderColor: 'divider', mb: 3 }}
          >
            <Tab label={`Filières (${filieres.length})`} />
            <Tab label={`Semestres (${semestres.length})`} />
            <Tab label={`Modules (${modules.length})`} />
          </Tabs>

          {activeTab === 0 && (
            <Stack spacing={2}>
              <Stack direction="row" justifyContent="flex-end">
                <Button
                  variant="contained"
                  color="secondary"
                  startIcon={<AddIcon />}
                  onClick={() => openCreateDialog('filiere')}
                  sx={{ fontWeight: 600 }}
                >
                  Nouvelle Filière
                </Button>
              </Stack>
              <FormationTable
                columns={filiereColumns}
                rows={filieres}
                loading={loading}
                emptyMessage="Aucune filière enregistrée."
                onEdit={(row) => openEditDialog('filiere', row)}
                onDelete={(row) => openDeleteDialog('filiere', row)}
              />
            </Stack>
          )}

          {activeTab === 1 && (
            <Stack spacing={2}>
              <Stack
                direction={{ xs: 'column', sm: 'row' }}
                spacing={2}
                justifyContent="space-between"
                alignItems={{ xs: 'stretch', sm: 'center' }}
              >
                <TextField
                  select
                  label="Filtrer par filière"
                  value={semestreFiliereFilter}
                  onChange={(e) => setSemestreFiliereFilter(e.target.value)}
                  size="small"
                  sx={{ minWidth: 260 }}
                >
                  <MenuItem value="">Toutes les filières</MenuItem>
                  {filieres.map((f) => (
                    <MenuItem key={f.id} value={f.id}>
                      {f.code} — {f.intitule}
                    </MenuItem>
                  ))}
                </TextField>

                <Button
                  variant="contained"
                  color="secondary"
                  startIcon={<AddIcon />}
                  onClick={() => openCreateDialog('semestre')}
                  disabled={filieres.length === 0}
                  sx={{ fontWeight: 600 }}
                >
                  Nouveau Semestre
                </Button>
              </Stack>
              <FormationTable
                columns={semestreColumns}
                rows={semestres}
                loading={loading}
                emptyMessage="Aucun semestre trouvé."
                onEdit={(row) => openEditDialog('semestre', row)}
                onDelete={(row) => openDeleteDialog('semestre', row)}
              />
            </Stack>
          )}

          {activeTab === 2 && (
            <Stack spacing={2}>
              <Stack
                direction={{ xs: 'column', md: 'row' }}
                spacing={2}
                justifyContent="space-between"
                alignItems={{ xs: 'stretch', md: 'center' }}
              >
                <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                  <TextField
                    select
                    label="Filtrer par filière"
                    value={moduleFiliereFilter}
                    onChange={(e) => handleModuleFiliereFilterChange(e.target.value)}
                    size="small"
                    sx={{ minWidth: 240 }}
                  >
                    <MenuItem value="">Toutes les filières</MenuItem>
                    {filieres.map((f) => (
                      <MenuItem key={f.id} value={f.id}>
                        {f.code} — {f.intitule}
                      </MenuItem>
                    ))}
                  </TextField>

                  <TextField
                    select
                    label="Filtrer par semestre"
                    value={moduleSemestreFilter}
                    onChange={(e) => setModuleSemestreFilter(e.target.value)}
                    size="small"
                    sx={{ minWidth: 240 }}
                  >
                    <MenuItem value="">Tous les semestres</MenuItem>
                    {availableModuleSemestres.map((s) => (
                      <MenuItem key={s.id} value={s.id}>
                        {s.code} ({s.anneeUniversitaire}) — {s.filiereCode}
                      </MenuItem>
                    ))}
                  </TextField>
                </Stack>

                <Button
                  variant="contained"
                  color="secondary"
                  startIcon={<AddIcon />}
                  onClick={() => openCreateDialog('module')}
                  disabled={allSemestres.length === 0}
                  sx={{ fontWeight: 600 }}
                >
                  Nouveau Module
                </Button>
              </Stack>
              <FormationTable
                columns={moduleColumns}
                rows={modules}
                loading={loading}
                emptyMessage="Aucun module trouvé."
                onEdit={(row) => openEditDialog('module', row)}
                onDelete={(row) => openDeleteDialog('module', row)}
              />
            </Stack>
          )}
        </CardContent>
      </Card>

      <FormationFormDialog
        open={formDialog.open}
        title={dialogConfig.title}
        fields={dialogConfig.fields}
        values={formDialog.values}
        submitting={submitting}
        onChange={handleFieldChange}
        onClose={closeFormDialog}
        onSubmit={handleSave}
      />

      <ConfirmDeleteDialog
        open={deleteDialog.open}
        title="Confirmer la suppression"
        description={deleteDescription}
        submitting={submitting}
        onClose={() => setDeleteDialog((prev) => ({ ...prev, open: false }))}
        onConfirm={handleConfirmDelete}
      />

      <Snackbar
        open={snackbar.open}
        autoHideDuration={5000}
        onClose={() => setSnackbar((prev) => ({ ...prev, open: false }))}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
      >
        <Alert
          onClose={() => setSnackbar((prev) => ({ ...prev, open: false }))}
          severity={snackbar.severity}
          variant="filled"
          sx={{ width: '100%' }}
        >
          {snackbar.message}
        </Alert>
      </Snackbar>
    </Stack>
  );
}

export default FormationsPage;
