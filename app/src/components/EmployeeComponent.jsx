// main page
import React from "react";
import EmployeeService from "../services/EmployeeService";
import Pagination from 'react-bootstrap/Pagination';
import Card from 'react-bootstrap/Card';
import Button from 'react-bootstrap/Button';
import Alert from 'react-bootstrap/Alert';
import Modal from 'react-bootstrap/Modal';
import Form from 'react-bootstrap/Form';

const PAGE_LIMIT = 5;
const PUT_KEYS = ['id', 'firstName', 'lastName', 'position', 'supervisor'];
const POST_KEYS = ['firstName', 'lastName', 'position', 'supervisor'];

const pickKeys = (obj, keys) =>
    Object.fromEntries(Object.entries(obj).filter(([key]) => keys.includes(key)));

class EmployeeComponent extends React.Component {

    state = {
        activePage          : undefined,
        totalN              : undefined,
        employees           : [],
        dialogType          : undefined,
        showDialog          : false,
        selectedEmp         : undefined,
        showAlert           : false,
        msgAlert            : '',
        typeAlert           : '',
        possibleSupervisors : []
    };

    componentDidMount() {
        EmployeeService.getTotal().then((response) => {
            const total = response.data.total;
            const startPage = Math.floor(total / PAGE_LIMIT / 2);
            this.setState({ totalN: total, activePage: startPage });
            this.loadPage(startPage);
        }, (error) => {
            console.error(error);
            this.setState({ totalN: 0, activePage: 0 });
            this.loadPage(0);
        });
    }

    loadPage(page) {
        EmployeeService.getEmployeePage(page, PAGE_LIMIT).then((response) => {
            this.setState({ employees: response.data.result });
        }, (error) => {
            console.error(error);
            this.setState({ employees: [] });
        });
    }

    maxPage() {
        return Math.floor(this.state.totalN / PAGE_LIMIT);
    }

    setActivePage = (n) => {
        const page = Math.min(Math.max(n, 0), this.maxPage());
        this.setState({ activePage: page });
        this.loadPage(page);
    };

    setFieldValue = (event, fieldName) => {
        const { selectedEmp } = this.state;
        if (!selectedEmp) {
            return;
        }

        const changed = { ...selectedEmp, [fieldName]: event.target.value };
        if (fieldName === 'supervisor') {
            changed["supervisorFullName"] = this.getChildrenTitle(event.target.children, event.target.value);
        }

        this.setState({ selectedEmp: changed });
    };

    getChildrenTitle(childrenCollection, id) {
        for (const option of childrenCollection) {
            if (option.innerText.endsWith('(' + id + ')')) {
                return option.innerText;
            }
        }
        return '';
    }

    // shows the result of a save / remove request, reloads the page on success
    handleRequest(request, successMsg) {
        request
            .then(() => {
                this.showAlert('success', successMsg);
                window.setTimeout(() => {
                    this.closeDialog();
                    window.location.reload();
                }, 1500);
            })
            .catch((error) => {
                this.showAlert('danger', error.response?.data?.errors);
            });
    }

    saveChanges = () => {
        const { selectedEmp, dialogType } = this.state;

        if (dialogType === 'employee') {
            this.handleRequest(EmployeeService.putEmployee(pickKeys(selectedEmp, PUT_KEYS)), 'Changes was saved!');
        }
        else if (dialogType === 'add') {
            this.handleRequest(EmployeeService.postEmployee(pickKeys(selectedEmp, POST_KEYS)), 'Changes was saved!');
        }
    };

    removeEmployee = () => {
        this.handleRequest(EmployeeService.delEmployeeById(this.state.selectedEmp["id"]), 'Employee was removed!');
    };

    closeDialog = () => {
        this.setState({ showDialog: false });
    };

    showDialog = (type, id) => {
        const selectedEmp = id === null
            ? { firstName: '', lastName: '', position: '', supervisor: '' }
            : { ...this.state.employees.find(emp => emp.id === id) };

        this.setState({
            selectedEmp,
            possibleSupervisors : [],
            showDialog          : true,
            dialogType          : type
        });

        EmployeeService.getPossibleSupervisors(id).then((response) => {
            this.setState({ possibleSupervisors: response.data.result });
        })
        .catch((error) => {
            this.showAlert('danger', error.response?.data?.errors);
        });
    };

    showAlert = (type, msg) => {
        this.setState({ showAlert: true, msgAlert: msg, typeAlert: type }, () => {
            window.setTimeout(() => {
                this.setState({ showAlert: false });
            }, 2500);
        });
    };

    getFromSelectEmp = (field) => {
        const { selectedEmp } = this.state;
        return selectedEmp ? selectedEmp[field] : '';
    };

    render() {
        const { activePage, employees, showDialog, dialogType, showAlert, msgAlert, typeAlert, possibleSupervisors } = this.state;
        const supervisor = this.getFromSelectEmp("supervisor");

        return (
            <>
                {employees.map(emp => (
                    <Card style={{ width: '40rem', textAlign: 'left' }}
                        id={'card-' + emp["id"]}
                        key={emp["id"]}
                    >
                        <Card.Body>
                            <Card.Title>{emp["fullName"]}</Card.Title>
                            <Card.Text as="div">
                                <div>Position: {emp["position"]}
                                {emp["supervisorFullName"] !== '' && (
                                    <p>Supervisor: {emp["supervisorFullName"]}</p>
                                )}
                                </div>
                            </Card.Text>
                            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                                <Button variant="primary"
                                    onClick={() => this.showDialog('employee', emp["id"])}>
                                        Employee info</Button>
                            </div>
                        </Card.Body>
                    </Card>
                ))}

                <div style={{ display: 'flex', justifyContent: 'space-between', width: '40rem' }}>
                    <Pagination>
                        <Pagination.First onClick={() => this.setActivePage(0)} />
                        <Pagination.Prev onClick={() => this.setActivePage(activePage - 1)} />
                        <Pagination.Item active>{activePage}</Pagination.Item>
                        <Pagination.Next onClick={() => this.setActivePage(activePage + 1)} />
                        <Pagination.Last onClick={() => this.setActivePage(this.maxPage())} />
                    </Pagination>

                    <Button variant="primary" onClick={() => this.showDialog('add', null)}>Add</Button>
                </div>

                <Modal show={showDialog} onHide={this.closeDialog}>
                    <Alert show={showAlert} variant={typeAlert}>
                        {msgAlert}
                    </Alert>
                    <Modal.Header closeButton>
                        <Modal.Title>
                            {dialogType === 'employee' ? 'Information about Employee' : 'Add new Employee'}
                        </Modal.Title>
                    </Modal.Header>
                    <Modal.Body>
                        {dialogType === 'employee' && (
                            <div>
                                <Form.Label>ID</Form.Label>
                                <Form.Control value={this.getFromSelectEmp("id")} readOnly />
                            </div>
                        )}
                        <div>
                            <Form.Label>First Name</Form.Label>
                            <Form.Control value={this.getFromSelectEmp("firstName")}
                                onChange={(e) => this.setFieldValue(e, 'firstName')}
                            />
                        </div>
                        <div>
                            <Form.Label>Last Name</Form.Label>
                            <Form.Control value={this.getFromSelectEmp("lastName")}
                                onChange={(e) => this.setFieldValue(e, 'lastName')}
                            />
                        </div>
                        <div>
                            <Form.Label>Position</Form.Label>
                            <Form.Control value={this.getFromSelectEmp("position")}
                                onChange={(e) => this.setFieldValue(e, 'position')}
                            />
                        </div>
                        <div>
                            <Form.Label>Supervisor</Form.Label>
                            <Form.Select aria-label="Supervisor"
                                onChange={(e) => this.setFieldValue(e, 'supervisor')}
                                value={supervisor}
                            >
                                <option value=""></option>
                                {supervisor !== '' && (
                                    <option value={supervisor}>{this.getFromSelectEmp("supervisorFullName")}</option>
                                )}
                                {possibleSupervisors
                                    .filter(sv => sv["id"] !== supervisor)
                                    .map(sv => (
                                        <option key={sv["id"]} value={sv["id"]}>{sv["fullName"]}</option>
                                    ))}
                            </Form.Select>
                        </div>
                        {dialogType === 'employee' && (
                            <div>
                                <Form.Label>Created</Form.Label>
                                <Form.Control value={this.getFromSelectEmp("created")} readOnly />
                            </div>
                        )}
                    </Modal.Body>
                    <Modal.Footer>
                        <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                            <Button variant="secondary" onClick={this.closeDialog}>
                                Close
                            </Button>
                            <Button variant="primary" onClick={this.saveChanges}>
                                Save Changes
                            </Button>
                            {dialogType === 'employee' && (
                                <Button variant="danger" onClick={this.removeEmployee}>
                                    Remove
                                </Button>
                            )}
                        </div>
                    </Modal.Footer>
                </Modal>
            </>
        );
    }
}

export default EmployeeComponent;
